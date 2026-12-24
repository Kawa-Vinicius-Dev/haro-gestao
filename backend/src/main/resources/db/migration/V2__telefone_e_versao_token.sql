-- Telefone opcional (WhatsApp) e versão do token para revogar sessões
-- ao desativar o usuário ou trocar a senha.
ALTER TABLE usuario ADD COLUMN telefone VARCHAR(20);
ALTER TABLE usuario ADD COLUMN token_versao INTEGER NOT NULL DEFAULT 0;
