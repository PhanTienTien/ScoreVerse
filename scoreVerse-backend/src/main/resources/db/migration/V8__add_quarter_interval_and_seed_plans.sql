-- Allow QUARTER billing interval and seed the three Pro plans

ALTER TABLE subscription_plans
    DROP CONSTRAINT chk_subscription_plans_interval;

ALTER TABLE subscription_plans
    ADD CONSTRAINT chk_subscription_plans_interval
        CHECK (billing_interval IN ('MONTH', 'QUARTER', 'YEAR'));

INSERT INTO subscription_plans (id, code, name, billing_interval, price_amount, currency, active)
VALUES
    (gen_random_uuid(), 'PRO_MONTHLY',   'Pro Tháng',   'MONTH',   49000,  'VND', true),
    (gen_random_uuid(), 'PRO_QUARTERLY', 'Pro 3 Tháng', 'QUARTER', 129000, 'VND', true),
    (gen_random_uuid(), 'PRO_YEARLY',    'Pro Năm',     'YEAR',    399000, 'VND', true)
ON CONFLICT (code) DO NOTHING;
