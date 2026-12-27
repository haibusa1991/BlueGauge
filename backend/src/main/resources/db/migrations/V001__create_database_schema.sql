CREATE TABLE dams
(
    code         VARCHAR(255) PRIMARY KEY,
    total_volume INT          NOT NULL
        CONSTRAINT total_volume_positive CHECK (total_volume > 0),
    dead_volume  INT          NOT NULL
        CONSTRAINT dead_volume_positive CHECK (dead_volume > 0),
        CONSTRAINT total_greater_than_dead CHECK (total_volume > dead_volume)
);

ALTER TABLE dams
    ADD CONSTRAINT chk_code CHECK (code IN ('ISKA',
                                            'BEIS',
                                            'SRBA',
                                            'HRSM',
                                            'YOVK',
                                            'YAST',
                                            'TICH',
                                            'KAMC',
                                            'YAPO',
                                            'ASEN',
                                            'BORO',
                                            'STUD',
                                            'DYAK',
                                            'KALI',
                                            'KARA',
                                            'PANC',
                                            'OGNY',
                                            'KULA',
                                            'RABI',
                                            'OGOS',
                                            'SOPO',
                                            'GODA',
                                            'BELO',
                                            'SAED',
                                            'GETR',
                                            'PORO',
                                            'AHEL',
                                            'ZHRE',
                                            'MASH',
                                            'DOML',
                                            'PYAS',
                                            'TOPO',
                                            'TRAK',
                                            'PCHE',
                                            'ALST',
                                            'KOPR',
                                            'BECH',
                                            'BELM',
                                            'CHAI',
                                            'GBSP',
                                            'GOBE',
                                            'SHPO',
                                            'BEGL',
                                            'TOCH',
                                            'BATA',
                                            'DOSP',
                                            'TSKA',
                                            'VACH',
                                            'KRIC',
                                            'KARD',
                                            'STKL',
                                            'IVAY',
                                            'OVCH',
                                            'ROKL'));

CREATE TABLE daily_dam_data
(
    id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    date    DATE NOT NULL,
    level   INT  NOT NULL CONSTRAINT level_not_negative CHECK (level >= 0),
    inflow  INT CONSTRAINT inflow_not_negative CHECK (inflow >= 0),
    outflow INT CONSTRAINT outflow_not_negative CHECK (outflow >= 0),
    trend VARCHAR(8)
        CONSTRAINT trends_in_list CHECK (trend in ('UP', 'DOWN', 'SIDE', 'OVERFLOW')),
    dam_code  VARCHAR(255) NOT NULL
        CONSTRAINT fk_daily_dam_status_dam REFERENCES dams (code) ON DELETE CASCADE,
    UNIQUE (date, dam_code)
);

CREATE INDEX idx_daily_dam_data_date
    ON daily_dam_data (date);

CREATE INDEX idx_daily_dam_data_dam_code_date
    ON daily_dam_data (dam_code, date);
