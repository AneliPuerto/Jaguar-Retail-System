-- Jaguar Retail System - Datos de ejemplo (SOLO DESARROLLO Y PRUEBAS)
-- Tarea 1.2: 3 bodegas, 4 usuarios (uno por rol), 10 productos con existencias. Es idempotente.
-- Tarea 2: cada producto lleva su código interno (JAG-0001...), el mismo que asigna la migración de schema.sql.
--
-- ADVERTENCIA: contiene contraseñas conocidas. BaseDatos se niega a cargarlo si JAGUAR_ENTORNO=produccion.
--
-- Credenciales de prueba:
--   admin / admin123                 -> Administrador Central
--   ventas_cdu / cdu123              -> Ventas CDU
--   ventas_sociales / sociales123    -> Ventas Sociales
--   ventas_matematicas / mate123     -> Ventas Matemáticas

INSERT INTO bodegas (id, nombre) VALUES
    (1, 'CDU'),
    (2, 'Sociales'),
    (3, 'Matemáticas')
ON CONFLICT DO NOTHING;

INSERT INTO usuarios (id, nombre, usuario, contrasena, rol, bodega_id) VALUES
    (1, 'Administrador Central', 'admin', 'pbkdf2_sha256$600000$SUhX7tcaHfFzqdV4j0Z5Ag==$VMJeEJI0J3FaXuokwDEduwGvd1IsfndQoXiICNbL1Ro=', 'ADMINISTRADOR_CENTRAL', NULL),
    (2, 'Ventas CDU', 'ventas_cdu', 'pbkdf2_sha256$600000$w/dsrNyRZ6WcbVGo3V7SBg==$x3fQafud/9xnkCa6tUxZbhTRuU/GFCioTqsZpTiX1vk=', 'VENTAS_CDU', 1),
    (3, 'Ventas Sociales', 'ventas_sociales', 'pbkdf2_sha256$600000$psOJijcQ7BaGMfp34XizUA==$T2UNuzS5SN4P+1AUNyXKCiN0c2Ec1fomT2epjLuqt/M=', 'VENTAS_SOCIALES', 2),
    (4, 'Ventas Matemáticas', 'ventas_matematicas', 'pbkdf2_sha256$600000$XT6uDvUy4qZThGic8cjptA==$66TGzTKg4PCpPdYQzMIHUTHG1GK2I+UwcyC4vN1y6sI=', 'VENTAS_MATEMATICAS', 3)
ON CONFLICT DO NOTHING;

INSERT INTO productos (id, codigo, codigo_barras, nombre, tipo, color, talla, costo_neto, precio_venta, proveedor) VALUES
    (1,  'JAG-0001', '7501000000011', 'Playera Jaguar',          'Playera',   'Azul',    'M',     85.00, 150.00, 'Textiles del Sureste'),
    (2,  'JAG-0002', '7501000000028', 'Playera Jaguar',          'Playera',   'Blanco',  'L',     85.00, 150.00, 'Textiles del Sureste'),
    (3,  'JAG-0003', '7501000000035', 'Sudadera UADY',           'Sudadera',  'Azul',    'M',    190.00, 320.00, 'Textiles del Sureste'),
    (4,  'JAG-0004', '7501000000042', 'Sudadera UADY',           'Sudadera',  'Gris',    'G',    190.00, 320.00, 'Textiles del Sureste'),
    (5,  'JAG-0005', '7501000000059', 'Gorra bordada UADY',      'Gorra',     'Negro',   'Única', 55.00, 110.00, 'Gorras Peninsular'),
    (6,  'JAG-0006', '7501000000066', 'Termo universitario',     'Accesorio', 'Plata',   'Única', 70.00, 140.00, 'Distribuidora Mérida'),
    (7,  'JAG-0007', '7501000000073', 'Libreta profesional',     'Papelería', 'Azul',    'Única', 18.00,  35.00, 'Papelera Yucateca'),
    (8,  'JAG-0008', '7501000000080', 'Mochila Jaguar',          'Accesorio', 'Negro',   'Única',210.00, 380.00, 'Distribuidora Mérida'),
    (9,  'JAG-0009', '7501000000097', 'Taza cerámica UADY',      'Accesorio', 'Blanco',  'Única', 32.00,  65.00, 'Distribuidora Mérida'),
    (10, 'JAG-0010', '7501000000103', 'Llavero Jaguar',          'Accesorio', 'Dorado',  'Única',  9.00,  25.00, 'Gorras Peninsular')
ON CONFLICT DO NOTHING;

-- Existencias por bodega (llave compuesta producto_id + bodega_id).
INSERT INTO existencias (producto_id, bodega_id, cantidad) VALUES
    (1, 1, 60), (1, 2, 15), (1, 3, 10),
    (2, 1, 50), (2, 2, 12),
    (3, 1, 40), (3, 3, 8),
    (4, 1, 35), (4, 2, 6),
    (5, 1, 70), (5, 2, 20), (5, 3, 20),
    (6, 1, 45), (6, 3, 12),
    (7, 1, 120), (7, 2, 30), (7, 3, 30),
    (8, 1, 25), (8, 2, 5),
    (9, 1, 60), (9, 3, 15),
    (10, 1, 150), (10, 2, 40), (10, 3, 40)
ON CONFLICT DO NOTHING;

-- Como se insertaron ids explícitos, se avanzan los contadores para que los próximos INSERT sin id no choquen.
SELECT setval(pg_get_serial_sequence('bodegas', 'id'), (SELECT MAX(id) FROM bodegas));
SELECT setval(pg_get_serial_sequence('usuarios', 'id'), (SELECT MAX(id) FROM usuarios));
SELECT setval(pg_get_serial_sequence('productos', 'id'), (SELECT MAX(id) FROM productos));