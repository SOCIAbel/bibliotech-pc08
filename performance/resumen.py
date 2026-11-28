"""Resume un archivo .jtl (CSV) de JMeter: muestras, tiempos y % de error por endpoint.

Uso: python performance/resumen.py resultados.jtl [--markdown]
Sale con código 1 si la verificación de stock falla o si el % de error global supera el 1 %.
"""
import csv
import statistics
import sys


def percentil(valores, p):
    if not valores:
        return 0
    orden = sorted(valores)
    k = max(0, min(len(orden) - 1, round(p / 100 * len(orden)) - 1))
    return orden[k]


def main(ruta, markdown):
    filas = list(csv.DictReader(open(ruta, encoding="utf-8")))
    etiquetas = {}
    for f in filas:
        etiquetas.setdefault(f["label"], []).append(f)

    inicio = min(int(f["timeStamp"]) for f in filas)
    fin = max(int(f["timeStamp"]) + int(f["elapsed"]) for f in filas)
    duracion = max((fin - inicio) / 1000, 0.001)

    cab = ["Endpoint", "Muestras", "Prom. (ms)", "Mediana", "p90", "p95", "Máx.", "% error", "Req/s"]
    lineas = []
    for etiqueta, grupo in etiquetas.items():
        t = [int(f["elapsed"]) for f in grupo]
        errores = sum(1 for f in grupo if f["success"] != "true")
        lineas.append([etiqueta, len(grupo), round(statistics.mean(t)), round(statistics.median(t)),
                       percentil(t, 90), percentil(t, 95), max(t), f"{100 * errores / len(grupo):.2f} %",
                       f"{len(grupo) / duracion:.1f}"])
    total_err = sum(1 for f in filas if f["success"] != "true")
    pct_global = 100 * total_err / len(filas)

    if markdown:
        print("| " + " | ".join(cab) + " |")
        print("|" + "---|" * len(cab))
        for l in lineas:
            print("| " + " | ".join(str(x) for x in l) + " |")
        print(f"\n**Total:** {len(filas)} peticiones en {duracion:.1f} s · error global {pct_global:.2f} %")
    else:
        for l in [cab] + lineas:
            print("  ".join(str(x).ljust(12) for x in l))
        print(f"Total: {len(filas)} peticiones en {duracion:.1f} s, error global {pct_global:.2f} %")

    fallos = [f for f in filas if f["success"] != "true"]
    for f in fallos[:10]:
        print(f"- {f['label']}: {f['responseCode']} {f['failureMessage'][:160]}", file=sys.stderr)

    verificacion = [f for f in filas if f["label"].startswith("Verificación")]
    if any(f["success"] != "true" for f in verificacion):
        print("::error::La verificación de stock falló: los ejemplares finales no coinciden con los iniciales",
              file=sys.stderr)
        return 1
    if pct_global > 1:
        print(f"::error::Error global {pct_global:.2f} % supera el umbral del 1 %", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], "--markdown" in sys.argv))
