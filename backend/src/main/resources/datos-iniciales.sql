-- Datos iniciales del perfil prod (PostgreSQL). Idempotente: no duplica si ya existen.
INSERT INTO estudiantes (dni, nombre, estado) VALUES ('70000001', 'Juan Perez', 'ACTIVO') ON CONFLICT (dni) DO NOTHING;
INSERT INTO estudiantes (dni, nombre, estado) VALUES ('70000002', 'Maria Quispe', 'ACTIVO') ON CONFLICT (dni) DO NOTHING;
INSERT INTO estudiantes (dni, nombre, estado) VALUES ('70000003', 'Carlos Mamani', 'INACTIVO') ON CONFLICT (dni) DO NOTHING;
INSERT INTO libros (isbn, titulo, autor, ejemplares_disponibles) VALUES ('978-0134685991', 'Effective Java', 'Joshua Bloch', 5) ON CONFLICT (isbn) DO NOTHING;
INSERT INTO libros (isbn, titulo, autor, ejemplares_disponibles) VALUES ('978-0132350884', 'Clean Code', 'Robert C. Martin', 3) ON CONFLICT (isbn) DO NOTHING;
INSERT INTO libros (isbn, titulo, autor, ejemplares_disponibles) VALUES ('978-0201633610', 'Design Patterns', 'Gamma et al.', 0) ON CONFLICT (isbn) DO NOTHING;
