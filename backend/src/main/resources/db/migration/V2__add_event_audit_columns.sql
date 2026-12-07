-- Auditoria por usuario: quem criou/atualizou/excluiu e quando a exclusao logica ocorreu.
-- Colunas nullable para nao quebrar registros ja existentes (criados antes desta migration).

ALTER TABLE events ADD COLUMN created_by VARCHAR(100);
ALTER TABLE events ADD COLUMN updated_by VARCHAR(100);
ALTER TABLE events ADD COLUMN deleted_at TIMESTAMP;
ALTER TABLE events ADD COLUMN deleted_by VARCHAR(100);
