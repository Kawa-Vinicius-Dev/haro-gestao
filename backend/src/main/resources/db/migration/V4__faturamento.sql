-- Faturamento bruto do dia, lançado pelo gerente no fechamento de caixa.
CREATE TABLE faturamento_dia (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT        NOT NULL REFERENCES empresa (id),
    data               DATE          NOT NULL,
    -- Sobra (+) ou falta (-) do caixa na conferência do fechamento. Nulo: não informado.
    diferenca_caixa    NUMERIC(10, 2),
    observacao         VARCHAR(500),
    lancado_por_id     BIGINT        NOT NULL REFERENCES usuario (id),
    lancado_em         TIMESTAMP     NOT NULL,
    atualizado_por_id  BIGINT REFERENCES usuario (id),
    atualizado_em      TIMESTAMP,
    CONSTRAINT uk_faturamento_empresa_data UNIQUE (empresa_id, data)
);

-- Entregas por motoboy segundo o cupom ("Entregadores"), para conferir com as lançadas nos turnos.
CREATE TABLE faturamento_entregador (
    faturamento_id  BIGINT   NOT NULL REFERENCES faturamento_dia (id) ON DELETE CASCADE,
    motoboy_id      BIGINT   NOT NULL REFERENCES usuario (id),
    entregas        INTEGER  NOT NULL,
    PRIMARY KEY (faturamento_id, motoboy_id)
);

-- Valor bruto e pedidos por canal de venda, como no cupom de fechamento (IFOOD, FOOD_99, TELEFONE...).
-- Novos canais não mudam o schema.
CREATE TABLE faturamento_canal (
    faturamento_id  BIGINT         NOT NULL REFERENCES faturamento_dia (id) ON DELETE CASCADE,
    canal           VARCHAR(20)    NOT NULL,
    valor           NUMERIC(12, 2) NOT NULL,
    pedidos         INTEGER,
    PRIMARY KEY (faturamento_id, canal)
);

-- Repasse de uma plataforma (iFood, 99 Food) por período; a taxa é o bruto do canal no período
-- menos o valor recebido.
CREATE TABLE repasse_plataforma (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT         NOT NULL REFERENCES empresa (id),
    plataforma         VARCHAR(20)    NOT NULL,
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
CREATE INDEX idx_repasse_empresa_periodo ON repasse_plataforma (empresa_id, plataforma, inicio, fim);
