CREATE TABLE dams
(
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    basin_code   VARCHAR(8)   NOT NULL,
    name         VARCHAR(255) NOT NULL,
    total_volume INT          NOT NULL,
    dead_volume  INT          NOT NULL
);

ALTER TABLE dams
    ADD CONSTRAINT chk_basin_code CHECK (basin_code IN ('BDDR',
                                                        'BDCHR',
                                                        'BDIBR',
                                                        'BDZBR'));

ALTER TABLE dams
    ADD CONSTRAINT chk_name CHECK (name IN ('ISKAR',
                                            'BELI_ISKAR',
                                            'SRECHENSKA_BARA',
                                            'HRISTO_SMIRNENSKI',
                                            'YOVKOVTSI',
                                            'YASTREBINO',
                                            'TICHA',
                                            'KAMCHIA',
                                            'YASNA_POLYANA',
                                            'ASENOVETS',
                                            'BOROVITSA',
                                            'STUDENA',
                                            'DYAKOVO',
                                            'KALIN',
                                            'KARAGYOL',
                                            'PANCHAREVO',
                                            'OGNYANOVO',
                                            'KULA',
                                            'RABISHA',
                                            'OGOSTA',
                                            'SOPOT',
                                            'GORNI_DABNIK',
                                            'BELI_LOM',
                                            'SAEDINENIE',
                                            'GEORGI_TRAIKOV',
                                            'POROY',
                                            'AHELOY',
                                            'ZHREBCHEVO',
                                            'MALKO_SHARKOVO',
                                            'DOMLYAN',
                                            'PYASACHNIK',
                                            'TOPOLNITSA',
                                            'TRAKIETS',
                                            'PCHELINA',
                                            'ALEXANDAR_STAMBOLIYSKI',
                                            'KOPRINKA',
                                            'BELMEKEN_CHAIRA',
                                            'BELMEKEN',
                                            'CHAIRA',
                                            'BOLYAM_BEGLIK_SHIROKA_POLYANA',
                                            'BOLYAM_BEGLIK',
                                            'SHIROKA_POLYANA',
                                            'BEGLIKA',
                                            'TOSHKOV_CHARK',
                                            'BATAK',
                                            'DOSPAT',
                                            'TSANKOV_KAMAK',
                                            'VACHA',
                                            'KRICHIM',
                                            'KARDZHALI',
                                            'STUDEN_KLADENETS',
                                            'IVAYLOVGRAD',
                                            'OVCHARITSA',
                                            'ROZOV_KLADENETS'));

CREATE TABLE dam_daily_data
(
    id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    date    DATE NOT NULL,
    volume  INT  NOT NULL,
    inflow  INT,
    outflow INT,
    dam_id  UUID
);

ALTER TABLE dam_daily_data
    ADD CONSTRAINT fk_dam_daily_data_dam
        FOREIGN KEY (dam_id)
            REFERENCES dams (id)
            ON DELETE CASCADE;
