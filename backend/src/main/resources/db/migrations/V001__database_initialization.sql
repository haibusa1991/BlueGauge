CREATE TABLE dams
(
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    basin_code   VARCHAR(8)   NOT NULL,
    name         VARCHAR(255) NOT NULL,
    total_volume INT          NOT NULL
        CONSTRAINT total_volume_positive CHECK (total_volume > 0),
    dead_volume  INT          NOT NULL
        CONSTRAINT dead_volume_positive CHECK (dead_volume > 0),
        CONSTRAINT total_greater_than_dead CHECK (total_volume > dead_volume)
);

CREATE TABLE daily_dam_status
(
    id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    date    DATE NOT NULL,
    level   INT  NOT NULL CONSTRAINT level_not_negative CHECK (level >= 0),
    inflow  INT CONSTRAINT inflow_not_negative CHECK (inflow >= 0),
    outflow INT CONSTRAINT outflow_not_negative CHECK (outflow >= 0),
    dam_id  UUID
        CONSTRAINT fk_daily_dam_status_dam REFERENCES dams (id) ON DELETE CASCADE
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
                                            'KAMCHIYA',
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
