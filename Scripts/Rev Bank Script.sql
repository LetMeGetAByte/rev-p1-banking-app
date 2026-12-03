-- DO NOT RUN THIS ENTIRE FILE AT ONCE
-- EACH BLOCK IS MEANT TO BE RUN INDIVIDUALLY

create or replace function luhn(base bigint) returns bigint as $$
declare
	total int := 0;
	digit int;
	rem bigint := base;
	is_second bool := true;
begin
	while rem > 0 loop
		digit := rem % 10;
		if is_second then
			digit := digit * 2;
			if digit > 9 then
				digit := digit - 9;
			end if;
		end if;

		total := total + digit;
		is_second := not is_second;
		rem := rem / 10;
	end loop;
	return (base * 10) + ((10 - (total % 10)) % 10);
end;
$$ language plpgsql strict immutable;
drop function if exists luhn(bigint);

create or replace function check_luhn(x bigint) returns boolean as $$
declare
	base bigint := x / 10;
begin
	return luhn(base) = x;
end;
$$ language plpgsql strict immutable;
drop function if exists check_luhn(bigint);

-- from postresql docs
CREATE OR REPLACE FUNCTION pseudo_encrypt(value bigint) returns bigint AS $$
DECLARE
	l1 bigint;
	l2 bigint;
	r1 bigint;
	r2 bigint;
	i int:=0;
BEGIN
	 l1:= (value >> 32) & 65535;
	 r1:= value & 65535;
	 WHILE i < 3 LOOP
	   l2 := r1;
	   r2 := l1 # ((((1366 * r1 + 150889) % 714025) / 714025.0) * 32767)::int;
	   l1 := l2;
	   r1 := r2;
	   i := i + 1;
	 END LOOP;
	 return ((r1 << 32) + l1);
END;
$$ LANGUAGE plpgsql strict immutable;
drop function if exists pseudo_encrypt(bigint);

create or replace function reset_no_limit_balance() returns trigger as $$
begin
	new.balance = 500000.00;
	return new;
end;
$$ language plpgsql volatile;
drop function if exists reset_no_limit_balance();

create or replace trigger reset_no_limit
before update of balance on accounts
for each row
when (new.id = 0)
execute function reset_no_limit_balance();
drop trigger if exists reset_no_limit;

create sequence if not exists id_seq
start with 164
increment by 1;
drop sequence if exists id_seq;

create table if not exists users (
	id serial primary key,
	username text unique not null,
	password text not null,
	fname text default 'John',
	lname text default 'Doe',
	level text default 'CUSTOMER' check (level in ('CUSTOMER', 'EMPLOYEE'))
);

create table if not exists accounts (
	id serial primary key,
	custid integer not null references users(id),
	accno bigint not null unique default luhn(pseudo_encrypt(nextval('id_seq'))) check (check_luhn(accno)),
	type text default 'CHECKING' check (type in ('CHECKING', 'SAVING')),
	standing text default 'GOOD' check (standing in ('GOOD', 'FROZEN', 'CLOSED')),
	balance decimal(17, 2) default 0.0
);

create table if not exists transactions (
	id serial primary key,
	orgno bigint not null references accounts(accno),
	destno bigint not null references accounts(accno),
	amount decimal(17, 2) default 0.0,
	obal decimal(17, 2) default 0.0,
	dbal decimal(17, 2) default 0.0,
	type text default 'TRANSFER' check (type = 'TRANSFER' or type = 'DEPOSIT' or type = 'WITHDRAWAL'),
	empid integer references users(id),
	timestamp timestamptz default CURRENT_TIMESTAMP
);

drop table users;
drop table accounts;
drop table transactions;

-- tests
select luhn(129506148904083);
select check_luhn(1295061489040838);