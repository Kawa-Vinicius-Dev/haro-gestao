-- Faturamento bruto do dia, lançado pelo gerente no fechamento de caixa.
CREATE TABLE faturamento_dia (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT        NOT NULL REFERENCES empresa (id),
    data               DATE          NOT NULL,
    observacao         VARCHAR(500),
    lancado_por_id     BIGINT        NOT NULL REFERENCES usuario (id),
    lancado_em         TIMESTAMP     NOT NULL,
    atualizado_por_id  BIGINT REFERENCES usuario (id),
    atualizado_em      TIMESTAMP,
    CONSTRAINT uk_faturamento_empresa_data UNIQUE (empresa_id, data)
);

-- Valor bruto por canal de venda (IFOOD, OUTROS...): novos canais não mudam o schema.
CREATE TABLE faturamento_canal (
    faturamento_id  BIGINT         NOT NULL REFERENCES faturamento_dia (id) ON DELETE CASCADE,
    canal           VARCHAR(20)    NOT NULL,
    valor           NUMERIC(12, 2) NOT NULL,
    PRIMARY KEY (faturamento_id, canal)
);

-- Repasse do iFood de um período; a taxa é o bruto iFood do período menos o valor recebido.
CREATE TABLE repasse_ifood (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT         NOT NULL REFERENCES empresa (id),
    inicio             DATE           NOT NULL,
    fim                DATE           NOT NULL,
    valor_recebido     NUMERIC(12, 2) NOT NULL,
    data_recebimento   DATE           NOT NULL,
    observacao         VARCHAR(500),
    lancado_por_id     BIGINT         NOT NULL REFERENCES usuario (id),
    lancado_em         TIMESTAMP      NOT NULL,
    atualizado_por_id  BIGINT REFERENCES usuario (id),
    atualizado_em      TIMESTAMP,
    CONSTRAINT ck_repasse_periodo CHECK (fim >= inicio)
);
CREATE INDEX idx_repasse_empresa_periodo ON repasse_ifood (empresa_id, inicio, fim);
