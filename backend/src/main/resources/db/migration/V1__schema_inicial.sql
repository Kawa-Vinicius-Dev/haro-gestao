CREATE TABLE empresa (
    id          BIGSERIAL PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    ativa       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em   TIMESTAMP    NOT NULL
);

CREATE TABLE usuario (
    id          BIGSERIAL PRIMARY KEY,
    empresa_id  BIGINT REFERENCES empresa (id),
    nome        VARCHAR(120) NOT NULL,
    email       VARCHAR(160) NOT NULL UNIQUE,
    senha_hash  VARCHAR(100) NOT NULL,
    papel       VARCHAR(20)  NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em   TIMESTAMP    NOT NULL
);
CREATE INDEX idx_usuario_empresa ON usuario (empresa_id);

CREATE TABLE configuracao_pagamento (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT        NOT NULL UNIQUE REFERENCES empresa (id),
    valor_manha        NUMERIC(10, 2) NOT NULL,
    valor_tarde        NUMERIC(10, 2) NOT NULL,
    valor_noite        NUMERIC(10, 2) NOT NULL,
    valor_por_entrega  NUMERIC(10, 2) NOT NULL,
    atualizado_em      TIMESTAMP     NOT NULL
);

CREATE TABLE jornada (
    id                   BIGSERIAL PRIMARY KEY,
    empresa_id           BIGINT        NOT NULL REFERENCES empresa (id),
    motoboy_id           BIGINT        NOT NULL REFERENCES usuario (id),
    data                 DATE          NOT NULL,
    quantidade_entregas  INTEGER       NOT NULL,
    valor_por_entrega    NUMERIC(10, 2) NOT NULL,
    status               VARCHAR(20)   NOT NULL,
    observacao           VARCHAR(500),
    registrado_por_id    BIGINT        NOT NULL REFERENCES usuario (id),
    aprovado_por_id      BIGINT REFERENCES usuario (id),
    aprovado_em          TIMESTAMP,
    criado_em            TIMESTAMP     NOT NULL,
    CONSTRAINT uk_jornada_motoboy_data UNIQUE (motoboy_id, data)
);
CREATE INDEX idx_jornada_empresa_data ON jornada (empresa_id, data);

CREATE TABLE jornada_turno (
    jornada_id  BIGINT        NOT NULL REFERENCES jornada (id) ON DELETE CASCADE,
    tipo        VARCHAR(10)   NOT NULL,
    valor       NUMERIC(10, 2) NOT NULL,
    PRIMARY KEY (jornada_id, tipo)
);

CREATE TABLE vale (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT        NOT NULL REFERENCES empresa (id),
    motoboy_id         BIGINT        NOT NULL REFERENCES usuario (id),
    data               DATE          NOT NULL,
    valor              NUMERIC(10, 2) NOT NULL,
    observacao         VARCHAR(500),
    status             VARCHAR(20)   NOT NULL,
    solicitado_por_id  BIGINT        NOT NULL REFERENCES usuario (id),
    aprovado_por_id    BIGINT REFERENCES usuario (id),
    aprovado_em        TIMESTAMP,
    criado_em          TIMESTAMP     NOT NULL
);
CREATE INDEX idx_vale_empresa_data ON vale (empresa_id, data);

CREATE TABLE item_estoque (
    id                        BIGSERIAL PRIMARY KEY,
    empresa_id                BIGINT         NOT NULL REFERENCES empresa (id),
    nome                      VARCHAR(120)   NOT NULL,
    unidade                   VARCHAR(20)    NOT NULL,
    estoque_minimo            NUMERIC(12, 3) NOT NULL,
    custo_unitario            NUMERIC(12, 2),
    contagem_diaria           BOOLEAN        NOT NULL,
    quantidade_atual          NUMERIC(12, 3),
    quantidade_atualizada_em  TIMESTAMP,
    ativo                     BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em                 TIMESTAMP      NOT NULL
);
CREATE INDEX idx_item_estoque_empresa ON item_estoque (empresa_id);

CREATE TABLE contagem_estoque (
    id              BIGSERIAL PRIMARY KEY,
    empresa_id      BIGINT       NOT NULL REFERENCES empresa (id),
    tipo            VARCHAR(10)  NOT NULL,
    realizada_em    TIMESTAMP    NOT NULL,
    responsavel_id  BIGINT       NOT NULL REFERENCES usuario (id),
    observacao      VARCHAR(500)
);
CREATE INDEX idx_contagem_empresa_tipo_data ON contagem_estoque (empresa_id, tipo, realizada_em);

-- Nome, unidade e custo são copiados do item para o histórico não mudar se o item for editado.
CREATE TABLE contagem_estoque_item (
    id              BIGSERIAL PRIMARY KEY,
    contagem_id     BIGINT         NOT NULL REFERENCES contagem_estoque (id) ON DELETE CASCADE,
    item_id         BIGINT         NOT NULL REFERENCES item_estoque (id),
    item_nome       VARCHAR(120)   NOT NULL,
    unidade         VARCHAR(20)    NOT NULL,
    estoque_minimo  NUMERIC(12, 3) NOT NULL,
    custo_unitario  NUMERIC(12, 2),
    quantidade      NUMERIC(12, 3) NOT NULL,
    CONSTRAINT uk_contagem_item UNIQUE (contagem_id, item_id)
);
CREATE INDEX idx_contagem_item_item ON contagem_estoque_item (item_id);

CREATE TABLE lancamento (
    id                 BIGSERIAL PRIMARY KEY,
    empresa_id         BIGINT         NOT NULL REFERENCES empresa (id),
    tipo               VARCHAR(10)    NOT NULL,
    categoria          VARCHAR(60)    NOT NULL,
    descricao          VARCHAR(255),
    valor              NUMERIC(12, 2) NOT NULL,
    data               DATE           NOT NULL,
    registrado_por_id  BIGINT         NOT NULL REFERENCES usuario (id),
    criado_em          TIMESTAMP      NOT NULL
);
CREATE INDEX idx_lancamento_empresa_data ON lancamento (empresa_id, data);
