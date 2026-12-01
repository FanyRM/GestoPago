-- Migración V9: Ampliación del catálogo de países, nacionalidades y ladas (80 países adicionales)
-- Inserción idempotente verificando por codigo_iso o descripcion para evitar duplicados

INSERT INTO catalogo_pais (descripcion, nacionalidad, codigo_iso, lada, activo)
SELECT v.descripcion, v.nacionalidad, v.codigo_iso, v.lada, TRUE
FROM (
    VALUES
        -- Latinoamérica y el Caribe
        ('Argentina', 'Argentina', 'ARG', '54'),
        ('Brasil', 'Brasileña', 'BRA', '55'),
        ('Chile', 'Chilena', 'CHL', '56'),
        ('Perú', 'Peruana', 'PER', '51'),
        ('Ecuador', 'Ecuatoriana', 'ECU', '593'),
        ('Venezuela', 'Venezolana', 'VEN', '58'),
        ('Bolivia', 'Boliviana', 'BOL', '591'),
        ('Paraguay', 'Paraguaya', 'PRY', '595'),
        ('Uruguay', 'Uruguaya', 'URY', '598'),
        ('Guatemala', 'Guatemalteca', 'GTM', '502'),
        ('Honduras', 'Hondureña', 'HND', '504'),
        ('El Salvador', 'Salvadoreña', 'SLV', '503'),
        ('Nicaragua', 'Nicaragüense', 'NIC', '505'),
        ('Costa Rica', 'Costarricense', 'CRI', '506'),
        ('Panamá', 'Panameña', 'PAN', '507'),
        ('Cuba', 'Cubana', 'CUB', '53'),
        ('República Dominicana', 'Dominicana', 'DOM', '1809'),
        ('Puerto Rico', 'Puertorriqueña', 'PRI', '1787'),
        ('Jamaica', 'Jamaiquina', 'JAM', '1876'),
        ('Haití', 'Haitiana', 'HTI', '509'),
        ('Trinidad y Tobago', 'Trinitense', 'TTO', '1868'),
        ('Belice', 'Beliceña', 'BLZ', '501'),

        -- Europa
        ('Reino Unido', 'Británica', 'GBR', '44'),
        ('Francia', 'Francesa', 'FRA', '33'),
        ('Alemania', 'Alemana', 'DEU', '49'),
        ('Italia', 'Italiana', 'ITA', '39'),
        ('Portugal', 'Portuguesa', 'PRT', '351'),
        ('Países Bajos', 'Neerlandesa', 'NLD', '31'),
        ('Bélgica', 'Belga', 'BEL', '32'),
        ('Suiza', 'Suiza', 'CHE', '41'),
        ('Austria', 'Austriaca', 'AUT', '43'),
        ('Suecia', 'Sueca', 'SWE', '46'),
        ('Noruega', 'Noruega', 'NOR', '47'),
        ('Dinamarca', 'Danesa', 'DNK', '45'),
        ('Finlandia', 'Finlandesa', 'FIN', '358'),
        ('Irlanda', 'Irlandesa', 'IRL', '353'),
        ('Polonia', 'Polaca', 'POL', '48'),
        ('República Checa', 'Checa', 'CZE', '420'),
        ('Grecia', 'Griega', 'GRC', '30'),
        ('Hungría', 'Húngara', 'HUN', '36'),
        ('Rumania', 'Rumana', 'ROU', '40'),
        ('Ucrania', 'Ucraniana', 'UKR', '380'),
        ('Rusia', 'Rusa', 'RUS', '7'),
        ('Turquía', 'Turca', 'TUR', '90'),
        ('Croacia', 'Croata', 'HRV', '385'),
        ('Bulgaria', 'Búlgara', 'BGR', '359'),
        ('Eslovaquia', 'Eslovaca', 'SVK', '421'),
        ('Serbia', 'Serbia', 'SRB', '381'),
        ('Islandia', 'Islandesa', 'ISL', '354'),
        ('Luxemburgo', 'Luxemburguesa', 'LUX', '352'),

        -- Asia y Medio Oriente
        ('Japón', 'Japonesa', 'JPN', '81'),
        ('China', 'China', 'CHN', '86'),
        ('Corea del Sur', 'Surcoreana', 'KOR', '82'),
        ('India', 'India', 'IND', '91'),
        ('Indonesia', 'Indonesia', 'IDN', '62'),
        ('Filipinas', 'Filipina', 'PHL', '63'),
        ('Tailandia', 'Tailandesa', 'THA', '66'),
        ('Vietnam', 'Vietnamita', 'VNM', '84'),
        ('Malasia', 'Malasia', 'MYS', '60'),
        ('Singapur', 'Singapurense', 'SGP', '65'),
        ('Pakistán', 'Pakistaní', 'PAK', '92'),
        ('Bangladés', 'Bangladesí', 'BGD', '880'),
        ('Israel', 'Israelí', 'ISR', '972'),
        ('Emiratos Árabes Unidos', 'Emiratí', 'ARE', '971'),
        ('Arabia Saudita', 'Saudí', 'SAU', '966'),
        ('Catar', 'Catarí', 'QAT', '974'),
        ('Kuwait', 'Kuwaití', 'KWT', '965'),
        ('Jordania', 'Jordana', 'JOR', '962'),
        ('Líbano', 'Libanesa', 'LBN', '961'),
        ('Taiwán', 'Taiwanesa', 'TWN', '886'),

        -- Oceanía
        ('Australia', 'Australiana', 'AUS', '61'),
        ('Nueva Zelanda', 'Neozelandesa', 'NZL', '64'),

        -- África
        ('Sudáfrica', 'Sudafricana', 'ZAF', '27'),
        ('Egipto', 'Egipcia', 'EGY', '20'),
        ('Marruecos', 'Marroquí', 'MAR', '212'),
        ('Nigeria', 'Nigeriana', 'NGA', '234'),
        ('Kenia', 'Keniana', 'KEN', '254'),
        ('Argelia', 'Argelina', 'DZA', '213'),
        ('Túnez', 'Tunecina', 'TUN', '216'),
        ('Ghana', 'Ghanesa', 'GHA', '233')
) AS v(descripcion, nacionalidad, codigo_iso, lada)
WHERE NOT EXISTS (
    SELECT 1
    FROM catalogo_pais p
    WHERE UPPER(COALESCE(p.codigo_iso, '')) = v.codigo_iso
       OR LOWER(p.descripcion) = LOWER(v.descripcion)
);
