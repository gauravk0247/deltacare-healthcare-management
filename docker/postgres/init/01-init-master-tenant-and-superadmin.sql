-- DeltaCare PostgreSQL first-time initialization script.
-- Creates the platform registry (tenants) and auth_users tables in the public schema if missing,
-- and idempotently seeds the master PLATFORM tenant (with keycloak_realm = 'master') and the
-- singleton SUPER_ADMIN account. If entries already exist, they are left untouched.
--
-- Default seeded SUPER_ADMIN credentials (rotate immediately after first login):
--   tenant_id: PLATFORM
--   username : superadmin
--   email    : superadmin@deltacare.com
--   password : SuperAdmin@123  (stored as BCrypt hash only)

CREATE TABLE IF NOT EXISTS public.tenants (
    id                UUID PRIMARY KEY,
    tenant_code       VARCHAR(64)  NOT NULL,
    organization_name VARCHAR(200) NOT NULL,
    domain            VARCHAR(150) NOT NULL,
    npi_number        VARCHAR(10),
    state_code        VARCHAR(2),
    contact_email     VARCHAR(150) NOT NULL,
    keycloak_org_id   VARCHAR(64),
    keycloak_realm    VARCHAR(100),
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_tenants_code   UNIQUE (tenant_code),
    CONSTRAINT uk_tenants_domain UNIQUE (domain)
);

CREATE INDEX IF NOT EXISTS idx_tenants_code ON public.tenants (tenant_code);
CREATE INDEX IF NOT EXISTS idx_tenants_npi  ON public.tenants (npi_number);

CREATE TABLE IF NOT EXISTS public.auth_users (
    id               UUID PRIMARY KEY,
    tenant_id        VARCHAR(64)  NOT NULL,
    keycloak_user_id VARCHAR(64),
    username         VARCHAR(100) NOT NULL,
    email            VARCHAR(150) NOT NULL,
    password_hash    VARCHAR(255) NOT NULL,
    full_name        VARCHAR(150) NOT NULL,
    role             VARCHAR(30)  NOT NULL,
    enabled          BOOLEAN      NOT NULL DEFAULT TRUE,
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted_at       TIMESTAMPTZ,
    created_by       UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_auth_users_tenant_username UNIQUE (tenant_id, username),
    CONSTRAINT uk_auth_users_tenant_email    UNIQUE (tenant_id, email)
);

CREATE INDEX IF NOT EXISTS idx_auth_users_tenant   ON public.auth_users (tenant_id);
CREATE INDEX IF NOT EXISTS idx_auth_users_username ON public.auth_users (username);
CREATE INDEX IF NOT EXISTS idx_auth_users_email    ON public.auth_users (email);
CREATE INDEX IF NOT EXISTS idx_auth_users_role     ON public.auth_users (role);
CREATE INDEX IF NOT EXISTS idx_auth_users_deleted  ON public.auth_users (deleted);

-- Master tenant entry (public schema, used for platform / SUPER_ADMIN operations)
INSERT INTO public.tenants (
    id,
    tenant_code,
    organization_name,
    domain,
    contact_email,
    keycloak_realm,
    active,
    created_at,
    updated_at
)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'PLATFORM',
    'DeltaCare Platform',
    'platform.deltacare.local',
    'superadmin@deltacare.com',
    'master',
    TRUE,
    NOW(),
    NOW()
)
ON CONFLICT (tenant_code) DO NOTHING;

-- Singleton SUPER_ADMIN user under the master PLATFORM tenant
INSERT INTO public.auth_users (
    id,
    tenant_id,
    username,
    email,
    password_hash,
    full_name,
    role,
    enabled,
    created_at,
    updated_at
)
VALUES (
    '00000000-0000-0000-0000-000000000002',
    'PLATFORM',
    'superadmin',
    'superadmin@deltacare.com',
    '$2a$10$JfdxIUCJQLEvjCKEXhRic.CnziAd/92VPMPJlUc97Q5.VuJXjU2P2',
    'System Super Admin',
    'SUPER_ADMIN',
    TRUE,
    NOW(),
    NOW()
)
ON CONFLICT (tenant_id, username) DO NOTHING;
