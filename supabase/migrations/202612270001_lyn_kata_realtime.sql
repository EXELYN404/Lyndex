-- Lyn Kata: server-authoritative rooms for the in-chat word game.

create table if not exists public.lyndex_game_words (
    position integer primary key,
    word text not null,
    clue text not null,
    forbidden text[] not null default '{}'
);

insert into public.lyndex_game_words (position, word, clue, forbidden) values
    (0, 'BAKSO', 'Makanan gurih berisi daging, biasanya disantap malam.', array['bulat', 'kuah', 'mie']),
    (1, 'KOPI', 'Minuman stimulan yang diseduh dari biji.', array['pahit', 'hitam', 'pagi']),
    (2, 'SENJA', 'Waktu menjelang malam saat warna jingga muncul.', array['oranye', 'langit', 'sore']),
    (3, 'SEPEDA', 'Kendaraan tanpa mesin, digerakkan kaki.', array['roda', 'kayuh', 'jalan']),
    (4, 'HUJAN', 'Turun dari langit saat mendung.', array['air', 'awan', 'payung']),
    (5, 'PASAR', 'Tempat orang bertemu untuk membeli dan menjual.', array['dagang', 'pagi', 'harga']),
    (6, 'KAMERA', 'Alat untuk merekam gambar atau video.', array['foto', 'lensa', 'jepret']),
    (7, 'GUNUNG', 'Daratan tinggi yang menjulang di atas sekitarnya.', array['tinggi', 'batu', 'hiking']),
    (8, 'LAYANGAN', 'Benda yang diterbangkan dengan bantuan angin.', array['benang', 'angin', 'langit']),
    (9, 'SEPATU', 'Dipakaikan di kaki sebelum berjalan keluar.', array['kaki', 'tali', 'alas'])
on conflict (position) do nothing;

create table if not exists public.lyndex_game_rooms (
    id uuid primary key default gen_random_uuid(),
    conversation_id uuid not null references public.conversations (id) on delete cascade,
    host_id uuid not null references public.profiles (id) on delete cascade,
    status text not null default 'lobby'
        check (status in ('lobby', 'playing', 'result', 'finished', 'cancelled')),
    round integer not null default 0,
    max_rounds integer not null default 5,
    word_position integer not null default 0,
    clue_giver_id uuid references public.profiles (id) on delete set null,
    guesser_id uuid references public.profiles (id) on delete set null,
    clue text,
    clue_submitted_at timestamptz,
    round_started_at timestamptz,
    round_ends_at timestamptz,
    last_round_correct boolean,
    last_round_guesser_id uuid references public.profiles (id) on delete set null,
    revealed_word text,
    winner_id uuid references public.profiles (id) on delete set null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create unique index if not exists lyndex_game_one_active_room
    on public.lyndex_game_rooms (conversation_id)
    where status in ('lobby', 'playing', 'result');

create table if not exists public.lyndex_game_players (
    room_id uuid not null references public.lyndex_game_rooms (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    score integer not null default 0,
    ready boolean not null default false,
    joined_at timestamptz not null default now(),
    primary key (room_id, user_id)
);

alter table public.lyndex_game_words enable row level security;
alter table public.lyndex_game_rooms enable row level security;
alter table public.lyndex_game_players enable row level security;

-- The game is intentionally RPC-only. No table is exposed to the anon or
-- authenticated roles; SECURITY DEFINER functions validate every action.
revoke all on table public.lyndex_game_words from anon, authenticated;
revoke all on table public.lyndex_game_rooms from anon, authenticated;
revoke all on table public.lyndex_game_players from anon, authenticated;

create or replace function public.lyndex_game_room_json(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_word public.lyndex_game_words%rowtype;
    v_players jsonb;
    v_you jsonb;
    v_user uuid := auth.uid();
    v_is_clue_giver boolean;
begin
    select * into v_room from public.lyndex_game_rooms where id = p_room;
    if not found then
        return null;
    end if;
    if not public.is_conversation_member(v_room.conversation_id, v_user) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;

    select * into v_word
    from public.lyndex_game_words
    where position = v_room.word_position;

    v_is_clue_giver := v_user = v_room.clue_giver_id;

    select coalesce(
        jsonb_agg(
            jsonb_build_object(
                'id', p.id,
                'username', p.username::text,
                'display_name', p.display_name,
                'avatar_url', p.avatar_url,
                'score', gp.score,
                'ready', gp.ready
            ) order by gp.joined_at
        ),
        '[]'::jsonb
    )
    into v_players
    from public.lyndex_game_players gp
    join public.profiles p on p.id = gp.user_id
    where gp.room_id = p_room;

    select jsonb_build_object(
        'id', gp.user_id,
        'is_host', coalesce(gp.user_id = v_room.host_id, false),
        'is_clue_giver', coalesce(gp.user_id = v_room.clue_giver_id, false),
        'is_guesser', coalesce(gp.user_id = v_room.guesser_id, false),
        'ready', gp.ready,
        'score', gp.score
    )
    into v_you
    from public.lyndex_game_players gp
    where gp.room_id = p_room and gp.user_id = v_user;

    return jsonb_build_object(
        'id', v_room.id,
        'conversation_id', v_room.conversation_id,
        'host_id', v_room.host_id,
        'status', v_room.status,
        'round', v_room.round,
        'max_rounds', v_room.max_rounds,
        'word_position', v_room.word_position,
        'clue_giver_id', v_room.clue_giver_id,
        'guesser_id', v_room.guesser_id,
        'clue', v_room.clue,
        'clue_submitted', v_room.clue is not null,
        'round_started_at', v_room.round_started_at,
        'round_ends_at', v_room.round_ends_at,
        'last_round_correct', v_room.last_round_correct,
        'last_round_guesser_id', v_room.last_round_guesser_id,
        'revealed_word', v_room.revealed_word,
        'winner_id', v_room.winner_id,
        'secret_word', case when v_room.status = 'playing' and v_is_clue_giver
            then v_word.word else null end,
        'forbidden_words', case when v_room.status = 'playing' and v_is_clue_giver
            then to_jsonb(v_word.forbidden) else '[]'::jsonb end,
        'players', v_players,
        'you', v_you
    );
end;
$$;

create or replace function public.lyndex_game_finalize_expired(p_room uuid)
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_word text;
begin
    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        return;
    end if;
    if v_room.status = 'playing'
        and v_room.round_ends_at is not null
        and now() >= v_room.round_ends_at then
        select word into v_word
        from public.lyndex_game_words
        where position = v_room.word_position;
        update public.lyndex_game_rooms
        set status = 'result',
            last_round_correct = false,
            last_round_guesser_id = v_room.guesser_id,
            revealed_word = v_word,
            updated_at = now()
        where id = p_room;
    end if;
end;
$$;

create or replace function public.create_game_room(p_conversation uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room uuid;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;
    if not public.is_conversation_member(p_conversation, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;

    perform pg_advisory_xact_lock(hashtextextended(p_conversation::text, 0));

    select id into v_room
    from public.lyndex_game_rooms
    where conversation_id = p_conversation
      and status in ('lobby', 'playing', 'result')
    order by created_at desc
    limit 1;

    if v_room is not null then
        return public.lyndex_game_room_json(v_room);
    end if;

    insert into public.lyndex_game_rooms (conversation_id, host_id)
    values (p_conversation, auth.uid())
    returning id into v_room;

    insert into public.lyndex_game_players (room_id, user_id)
    values (v_room, auth.uid());

    return public.lyndex_game_room_json(v_room);
end;
$$;

create or replace function public.join_game_room(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_count integer;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not public.is_conversation_member(v_room.conversation_id, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;
    if v_room.status in ('finished', 'cancelled') then
        raise exception 'Room sudah selesai';
    end if;
    if exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        return public.lyndex_game_room_json(p_room);
    end if;
    if v_room.status <> 'lobby' then
        raise exception 'Room sudah berjalan';
    end if;
    select count(*) into v_count
    from public.lyndex_game_players
    where room_id = p_room;
    if v_count >= 2 then
        raise exception 'Room sudah penuh';
    end if;

    insert into public.lyndex_game_players (room_id, user_id)
    values (p_room, auth.uid());

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.set_game_ready(p_room uuid, p_ready boolean)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_count integer;
    v_ready_count integer;
    v_guesser uuid;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        raise exception 'Kamu belum bergabung di room ini';
    end if;
    if v_room.status <> 'lobby' then
        raise exception 'Room sudah dimulai';
    end if;

    update public.lyndex_game_players
    set ready = p_ready
    where room_id = p_room and user_id = auth.uid();

    select count(*), count(*) filter (where ready)
    into v_count, v_ready_count
    from public.lyndex_game_players
    where room_id = p_room;

    if v_count = 2 and v_ready_count = 2 then
        select user_id into v_guesser
        from public.lyndex_game_players
        where room_id = p_room and user_id <> v_room.host_id
        limit 1;

        update public.lyndex_game_rooms
        set status = 'playing',
            round = 1,
            word_position = 0,
            clue_giver_id = v_room.host_id,
            guesser_id = v_guesser,
            clue = null,
            clue_submitted_at = null,
            round_started_at = now(),
            round_ends_at = now() + interval '60 seconds',
            last_round_correct = null,
            last_round_guesser_id = null,
            revealed_word = null,
            winner_id = null,
            updated_at = now()
        where id = p_room;

        update public.lyndex_game_players
        set ready = false
        where room_id = p_room;
    end if;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.submit_game_clue(p_room uuid, p_clue text)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_word public.lyndex_game_words%rowtype;
    v_norm text;
    v_secret text;
    v_bad text;
    v_forbidden text;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;
    if p_clue is null or length(trim(p_clue)) < 3 then
        raise exception 'Petunjuk terlalu pendek';
    end if;
    if length(trim(p_clue)) > 240 then
        raise exception 'Petunjuk terlalu panjang';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not public.is_conversation_member(v_room.conversation_id, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;
    if v_room.status <> 'playing' then
        raise exception 'Ronde belum berjalan';
    end if;
    if auth.uid() <> v_room.clue_giver_id then
        raise exception 'Bukan giliranmu memberi petunjuk';
    end if;
    if v_room.clue is not null then
        raise exception 'Petunjuk sudah dikirim';
    end if;

    select * into v_word
    from public.lyndex_game_words
    where position = v_room.word_position;

    v_norm := regexp_replace(lower(trim(p_clue)), '[^a-z0-9]', '', 'g');
    v_secret := regexp_replace(lower(v_word.word), '[^a-z0-9]', '', 'g');
    if v_norm like '%' || v_secret || '%' then
        raise exception 'Petunjuk tidak boleh menyebut kata rahasia';
    end if;
    foreach v_bad in array v_word.forbidden loop
        v_forbidden := regexp_replace(lower(v_bad), '[^a-z0-9]', '', 'g');
        if v_forbidden <> '' and v_norm like '%' || v_forbidden || '%' then
            raise exception 'Petunjuk tidak boleh menyebut "%"', v_bad;
        end if;
    end loop;

    update public.lyndex_game_rooms
    set clue = trim(p_clue),
        clue_submitted_at = now(),
        updated_at = now()
    where id = p_room;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.submit_game_guess(p_room uuid, p_guess text)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_word public.lyndex_game_words%rowtype;
    v_norm text;
    v_secret text;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;
    if p_guess is null or length(trim(p_guess)) = 0 then
        raise exception 'Tulis tebakanmu';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not public.is_conversation_member(v_room.conversation_id, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;
    if v_room.status <> 'playing' then
        raise exception 'Ronde sudah selesai';
    end if;
    if auth.uid() <> v_room.guesser_id then
        raise exception 'Bukan giliranmu menebak';
    end if;
    if v_room.clue is null then
        raise exception 'Tunggu petunjuk dari pemain lain';
    end if;

    select * into v_word
    from public.lyndex_game_words
    where position = v_room.word_position;

    v_norm := regexp_replace(lower(trim(p_guess)), '[^a-z0-9]', '', 'g');
    v_secret := regexp_replace(lower(v_word.word), '[^a-z0-9]', '', 'g');

    if v_norm <> v_secret then
        raise exception 'Tebakan belum tepat';
    end if;

    update public.lyndex_game_players
    set score = score + 1
    where room_id = p_room and user_id = auth.uid();

    update public.lyndex_game_rooms
    set status = 'result',
        last_round_correct = true,
        last_round_guesser_id = auth.uid(),
        revealed_word = v_word.word,
        updated_at = now()
    where id = p_room;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.skip_game_round(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_word text;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        raise exception 'Kamu belum bergabung di room ini';
    end if;
    if v_room.status <> 'playing' then
        raise exception 'Ronde sudah selesai';
    end if;

    select word into v_word
    from public.lyndex_game_words
    where position = v_room.word_position;

    update public.lyndex_game_rooms
    set status = 'result',
        last_round_correct = false,
        last_round_guesser_id = v_room.guesser_id,
        revealed_word = v_word,
        updated_at = now()
    where id = p_room;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.next_game_round(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_winner uuid;
    v_tied integer;
    v_next_position integer;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    perform public.lyndex_game_finalize_expired(p_room);

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        raise exception 'Kamu belum bergabung di room ini';
    end if;
    if v_room.status <> 'result' then
        raise exception 'Ronde belum selesai';
    end if;

    if v_room.round >= v_room.max_rounds then
        select user_id into v_winner
        from public.lyndex_game_players
        where room_id = p_room
        order by score desc, joined_at asc
        limit 1;

        select count(*) into v_tied
        from public.lyndex_game_players
        where room_id = p_room
          and score = (
              select max(score) from public.lyndex_game_players where room_id = p_room
          );

        if v_tied > 1 then
            v_winner := null;
        end if;

        update public.lyndex_game_rooms
        set status = 'finished',
            winner_id = v_winner,
            updated_at = now()
        where id = p_room;
    else
        select (v_room.word_position + 1) % count(*) into v_next_position
        from public.lyndex_game_words;

        update public.lyndex_game_rooms
        set status = 'playing',
            round = v_room.round + 1,
            word_position = v_next_position,
            clue_giver_id = v_room.guesser_id,
            guesser_id = v_room.clue_giver_id,
            clue = null,
            clue_submitted_at = null,
            round_started_at = now(),
            round_ends_at = now() + interval '60 seconds',
            last_round_correct = null,
            last_round_guesser_id = null,
            revealed_word = null,
            updated_at = now()
        where id = p_room;
    end if;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.restart_game_room(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        raise exception 'Room tidak ditemukan';
    end if;
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        raise exception 'Kamu belum bergabung di room ini';
    end if;
    if v_room.status <> 'finished' then
        raise exception 'Game belum selesai';
    end if;

    update public.lyndex_game_rooms
    set status = 'lobby',
        round = 0,
        word_position = 0,
        clue_giver_id = null,
        guesser_id = null,
        clue = null,
        clue_submitted_at = null,
        round_started_at = null,
        round_ends_at = null,
        last_round_correct = null,
        last_round_guesser_id = null,
        revealed_word = null,
        winner_id = null,
        updated_at = now()
    where id = p_room;

    update public.lyndex_game_players
    set score = 0, ready = false
    where room_id = p_room;

    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.leave_game_room(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room public.lyndex_game_rooms%rowtype;
    v_new_host uuid;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;

    select * into v_room
    from public.lyndex_game_rooms
    where id = p_room
    for update;
    if not found then
        return jsonb_build_object('ok', true);
    end if;
    if not public.is_conversation_member(v_room.conversation_id, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        return jsonb_build_object('ok', true);
    end if;

    delete from public.lyndex_game_players
    where room_id = p_room and user_id = auth.uid();

    if not exists (
        select 1 from public.lyndex_game_players where room_id = p_room
    ) then
        update public.lyndex_game_rooms
        set status = 'cancelled', updated_at = now()
        where id = p_room;
    elsif v_room.status in ('playing', 'result') then
        update public.lyndex_game_rooms
        set status = 'cancelled', updated_at = now()
        where id = p_room;
    else
        if v_room.host_id = auth.uid() then
            select user_id into v_new_host
            from public.lyndex_game_players
            where room_id = p_room
            order by joined_at asc
            limit 1;
            update public.lyndex_game_rooms
            set host_id = v_new_host, updated_at = now()
            where id = p_room;
        end if;
        update public.lyndex_game_players
        set ready = false
        where room_id = p_room;
    end if;

    return jsonb_build_object('ok', true);
end;
$$;

create or replace function public.get_game_room(p_room uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;
    perform public.lyndex_game_finalize_expired(p_room);
    return public.lyndex_game_room_json(p_room);
end;
$$;

create or replace function public.get_active_game_room(p_conversation uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, auth
as $$
declare
    v_room uuid;
begin
    if auth.uid() is null then
        raise exception 'Belum masuk';
    end if;
    if not public.is_conversation_member(p_conversation, auth.uid()) then
        raise exception 'Kamu bukan anggota percakapan ini';
    end if;

    select id into v_room
    from public.lyndex_game_rooms
    where conversation_id = p_conversation
      and status in ('lobby', 'playing', 'result')
    order by created_at desc
    limit 1;

    if v_room is null then
        return null;
    end if;
    perform public.lyndex_game_finalize_expired(v_room);
    return public.lyndex_game_room_json(v_room);
end;
$$;

revoke all on function public.lyndex_game_room_json(uuid) from public, anon, authenticated;
revoke all on function public.lyndex_game_finalize_expired(uuid) from public, anon, authenticated;
grant execute on function public.create_game_room(uuid) to authenticated;
grant execute on function public.join_game_room(uuid) to authenticated;
grant execute on function public.set_game_ready(uuid, boolean) to authenticated;
grant execute on function public.submit_game_clue(uuid, text) to authenticated;
grant execute on function public.submit_game_guess(uuid, text) to authenticated;
grant execute on function public.skip_game_round(uuid) to authenticated;
grant execute on function public.next_game_round(uuid) to authenticated;
grant execute on function public.restart_game_room(uuid) to authenticated;
grant execute on function public.leave_game_room(uuid) to authenticated;
grant execute on function public.get_game_room(uuid) to authenticated;
grant execute on function public.get_active_game_room(uuid) to authenticated;

notify pgrst, 'reload schema';
