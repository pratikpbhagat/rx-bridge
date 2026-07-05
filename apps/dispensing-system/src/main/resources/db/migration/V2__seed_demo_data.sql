-- Demo/dev seed data only. Password for all seeded accounts: password123

-- RLS is enforced for real (the app connects as an ordinary, non-superuser
-- role — see infra/dispensing-db-init/01-create-runtime-role.sh), and
-- Flyway's own session has no app.current_role set, so the inventory
-- policy below would otherwise reject this seed INSERT.
SELECT set_config('app.current_role', 'MANAGER', false);

INSERT INTO dispensing_staff_users (email, password_hash, full_name, role) VALUES
    ('dispenser@rxbridge.dev', '$2b$12$FSOSmMP8x1nI7LHU.FWXyOU4QOCU9L.3PCHN1TDtDEczgKyJxiz1u', 'Dana Dispenser', 'DISPENSER'),
    ('manager@rxbridge.dev', '$2b$12$O2.Yy.CxzcUpOAjTTjCJHuqeX7WV0xNGedEWP8TZf24XIzHwglOOm', 'Morgan Manager', 'MANAGER');

INSERT INTO inventory (sku, description, quantity_on_hand, reorder_threshold) VALUES
    ('SKU-SERTRALINE-50MG', 'Sertraline 50mg, 28 tablets', 500, 50),
    ('SKU-FINASTERIDE-1MG', 'Finasteride 1mg, 28 tablets', 300, 30),
    ('SKU-SILDENAFIL-50MG', 'Sildenafil 50mg, 8 tablets', 400, 40);
