-- Catalogo de demo: suficiente para que el listado pagine (12 por pagina) y para
-- que los filtros por categoria y rango de precio tengan algo que discriminar.

insert into products (name, description, category, price, stock, created_at, updated_at, version) values
    ('Clean Code',              'Manual de artesania del software de Robert C. Martin',   'books',       41.90,  18, now(), now(), 0),
    ('Clean Architecture',      'Guia de estructura y limites de un sistema',             'books',       46.50,  12, now(), now(), 0),
    ('Refactoring',             'Mejorar el diseno del codigo existente, 2a edicion',     'books',       52.00,   9, now(), now(), 0),
    ('Domain-Driven Design',    'Afrontar la complejidad en el corazon del software',     'books',       58.75,   5, now(), now(), 0),
    ('The Pragmatic Programmer','De aprendiz a maestro, edicion 20 aniversario',          'books',       44.20,  14, now(), now(), 0),
    ('Teclado mecanico TKL',    'Switches tactiles, retroiluminado, layout espanol',      'electronics', 119.99,  25, now(), now(), 0),
    ('Raton ergonomico',        'Vertical, inalambrico, 4000 dpi',                        'electronics',  54.90,  31, now(), now(), 0),
    ('Monitor 27 pulgadas',     'IPS 2560x1440, 144 Hz, altura regulable',                'electronics', 289.00,   7, now(), now(), 0),
    ('Auriculares con cancelacion', 'Bluetooth 5.3, 30 h de autonomia',                   'electronics', 179.50,  16, now(), now(), 0),
    ('Webcam 1080p',            'Enfoque automatico, microfono estereo',                  'electronics',  62.30,  22, now(), now(), 0),
    ('Soporte para portatil',   'Aluminio, altura e inclinacion ajustables',              'accessories',  34.95,  40, now(), now(), 0),
    ('Alfombrilla XL',          'Superficie de tela, base antideslizante, 90x40 cm',      'accessories',  18.00,  55, now(), now(), 0),
    ('Kit de limpieza',         'Para pantallas y teclados, sin alcohol',                 'accessories',  12.50,  60, now(), now(), 0),
    ('Hub USB-C 7 en 1',        'HDMI, lector SD, 3 x USB-A, carga de 100 W',             'accessories',  48.80,  27, now(), now(), 0),
    ('Lampara de escritorio',   'LED, temperatura de color regulable, brazo articulado',  'accessories',  39.99,  19, now(), now(), 0);
