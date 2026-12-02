-- HaiGulaku: tabel penyimpanan data terenkripsi + aturan akses (RLS)
-- Tempel seluruh isi file ini di Supabase > SQL Editor > Run.
-- Server hanya menyimpan data yang SUDAH dienkripsi di perangkat (kunci dari PIN), jadi isinya tidak bisa dibaca server.

create table if not exists public.vaults (
  user_id     uuid primary key references auth.users(id) on delete cascade,
  salt        text        not null check (char_length(salt) between 16 and 64),
  vault       text        not null check (char_length(vault) <= 2000000),
  consent_at  timestamptz not null,               -- bukti persetujuan UU PDP
  updated_at  timestamptz not null default now()
);

alter table public.vaults enable row level security;
revoke all on public.vaults from anon;

drop policy if exists "baca milik sendiri"  on public.vaults;
drop policy if exists "tambah milik sendiri" on public.vaults;
drop policy if exists "ubah milik sendiri"   on public.vaults;
drop policy if exists "hapus milik sendiri"  on public.vaults;
create policy "baca milik sendiri"   on public.vaults for select using (auth.uid() = user_id);
create policy "tambah milik sendiri" on public.vaults for insert with check (auth.uid() = user_id);
create policy "ubah milik sendiri"   on public.vaults for update using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "hapus milik sendiri"  on public.vaults for delete using (auth.uid() = user_id);

-- Hapus akun (hak penghapusan data, UU PDP): menghapus pengguna dan seluruh datanya.
create or replace function public.delete_my_account()
returns void language plpgsql security definer set search_path = '' as $$
begin
  delete from auth.users where id = auth.uid();
end;
$$;
revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
