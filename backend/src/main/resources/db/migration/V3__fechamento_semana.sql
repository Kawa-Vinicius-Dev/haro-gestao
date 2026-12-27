-- Semana de pagamento fechada pelo gestor: turnos e vales dela ficam só leitura.
-- Reabrir (só o dono) remove a linha; quem reabriu fica registrado em log.
CREATE TABLE fechamento_semana (
    id            BIGSERIAL PRIMARY KEY,
    empresa_id    BIGINT       NOT NULL REFERENCES empresa (id),
    inicio        DATE         NOT NULL,
    fechada_em    TIMESTAMP    NOT NULL,
    fechada_por_id BIGINT      NOT NULL REFERENCES usuario (id),
    CONSTRAINT uk_fechamento_semana UNIQUE (empresa_id, inicio)
);
