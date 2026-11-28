-- POC bootstrap credentials; do not use this account in production.
INSERT INTO users (id, username, password_hash, full_name, email, active, created_at)
VALUES (
    '00000000-0000-4000-8000-000000000001',
    'bootstrap.admin',
    '$2a$10$M0QjldUuWTU46yOVICswD.ZJWMle4teQII1f7pcfSiUNwP0eLGsri',
    'Bootstrap Admin',
    'bootstrap.admin@example.com',
    TRUE,
    NOW()
);

INSERT INTO user_roles (user_id, role_name)
VALUES ('00000000-0000-4000-8000-000000000001', 'ADMIN');
