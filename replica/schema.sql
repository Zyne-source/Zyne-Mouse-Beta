-- Skema backend app key mapper Android. Postgres (Supabase).
-- Semua waktu timestamptz (UTC). Saldo otoritatif di server.

create extension if not exists pgcrypto;

create table app_config (
  key text primary key,
  value jsonb not null,
  updated_at timestamptz not null default now()
);
insert into app_config (key, value) values
  ('credit_cost_per_game', '1'),  -- 1 kredit = 1 game dimainkan, dipotong saat sesi dimulai
  ('credit_cap', '100'),
  ('ad_reward_credits', '10'),
  ('ad_rewards_per_day', '10');

create table profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  short_id text not null unique default encode(gen_random_bytes(4), 'hex'),
  device_hash text,
  is_vip boolean not null default false,
  vip_until timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint short_id_format check (short_id ~ '^[0-9a-f]{8}$')
);
create index on profiles (device_hash);

create table credit_balances (
  user_id uuid primary key references profiles(id) on delete cascade,
  balance integer not null default 100,
  updated_at timestamptz not null default now(),
  constraint balance_range check (balance >= 0 and balance <= 100)
);

create table credit_ledger (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  delta integer not null,
  reason text not null
    check (reason in ('grant_initial','ad_reward','session_use','vip_adjust','manual')),
  idempotency_key text not null,
  ref_id uuid,
  created_at timestamptz not null default now(),
  unique (user_id, idempotency_key)
);
create index on credit_ledger (user_id, created_at desc);

create table ad_rewards (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  transaction_id text not null unique,
  ad_unit text not null,
  credits integer not null check (credits > 0),
  verified_at timestamptz not null default now()
);
create index on ad_rewards (user_id, verified_at desc);

create table subscriptions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  product_id text not null,
  purchase_token text not null unique,
  status text not null
    check (status in ('active','grace','on_hold','cancelled','expired')),
  expires_at timestamptz not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index on subscriptions (user_id, expires_at desc);

create table keymap_profiles (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  package_name text not null,
  name text not null,
  bindings jsonb not null default '[]',
  sensitivity numeric(5,2) not null default 1.00 check (sensitivity > 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index on keymap_profiles (user_id, package_name);

create table play_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references profiles(id) on delete cascade,
  package_name text not null,
  status text not null default 'active' check (status in ('active','ended','expired')),
  started_at timestamptz not null default now(),
  last_heartbeat_at timestamptz not null default now(),
  ended_at timestamptz,
  credits_used integer not null default 0 check (credits_used >= 0),
  constraint ended_after_start check (ended_at is null or ended_at >= started_at)
);
create unique index one_active_session_per_user on play_sessions (user_id) where status = 'active';
create index on play_sessions (status, last_heartbeat_at);

-- Row Level Security
alter table profiles enable row level security;
alter table credit_balances enable row level security;
alter table credit_ledger enable row level security;
alter table ad_rewards enable row level security;
alter table subscriptions enable row level security;
alter table keymap_profiles enable row level security;
alter table play_sessions enable row level security;
alter table app_config enable row level security;

create policy own_profile on profiles for select using (id = auth.uid());
create policy own_balance on credit_balances for select using (user_id = auth.uid());
create policy own_ledger on credit_ledger for select using (user_id = auth.uid());
create policy own_ad_rewards on ad_rewards for select using (user_id = auth.uid());
create policy own_subscriptions on subscriptions for select using (user_id = auth.uid());
create policy own_sessions on play_sessions for select using (user_id = auth.uid());
create policy own_keymaps_select on keymap_profiles for select using (user_id = auth.uid());
create policy own_keymaps_insert on keymap_profiles for insert with check (user_id = auth.uid());
create policy own_keymaps_update on keymap_profiles for update using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy own_keymaps_delete on keymap_profiles for delete using (user_id = auth.uid());
create policy public_config on app_config for select using (true);
-- Tulis ke credit_*, ad_rewards, subscriptions, play_sessions hanya lewat Edge Function (service role, melewati RLS).

-- Saldo mengikuti ledger; trigger menjaga batas 0..100.
create or replace function apply_ledger_delta() returns trigger
language plpgsql security definer as $$
begin
  update credit_balances
     set balance = least(100, greatest(0, balance + new.delta)),
         updated_at = now()
   where user_id = new.user_id;
  return new;
end $$;

create trigger credit_ledger_apply after insert on credit_ledger
for each row execute function apply_ledger_delta();
