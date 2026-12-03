-- Regra de inatividade: último acesso da conta e registro dos avisos enviados (um por dia, por conta).
ALTER TABLE app_user ADD COLUMN last_login_at TIMESTAMP WITH TIME ZONE;
-- Contas antigas: a melhor aproximação do último acesso é a última atualização conhecida.
UPDATE app_user SET last_login_at = updated_at WHERE last_login_at IS NULL;

CREATE TABLE aviso_inatividade (
    user_id UUID NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    data_aviso DATE NOT NULL,
    dias_sem_entrar INT NOT NULL,
    PRIMARY KEY (user_id, data_aviso)
);
