-- Lyn Kata group rooms: up to eight players, rotating clue giver, all other
-- players race to guess first.

alter table public.lyndex_game_rooms
    add column if not exists max_players integer not null default 8;

alter table public.lyndex_game_rooms
    drop constraint if exists lyndex_game_rooms_max_players_check;
alter table public.lyndex_game_rooms
    add constraint lyndex_game_rooms_max_players_check
    check (max_players between 2 and 8);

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
            ) order by gp.joined_at, gp.user_id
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
        'is_guesser', coalesce(
            v_room.status = 'playing' and gp.user_id <> v_room.clue_giver_id,
            false
        ),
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
        'max_players', v_room.max_players,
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
    if v_count >= v_room.max_players then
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

    if v_count >= 2 and v_ready_count = v_count then
        update public.lyndex_game_rooms
        set status = 'playing',
            round = 1,
            word_position = 0,
            clue_giver_id = v_room.host_id,
            guesser_id = null,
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
    if not exists (
        select 1 from public.lyndex_game_players
        where room_id = p_room and user_id = auth.uid()
    ) then
        raise exception 'Kamu belum bergabung di room ini';
    end if;
    if v_room.status <> 'playing' then
        raise exception 'Ronde sudah selesai';
    end if;
    if auth.uid() = v_room.clue_giver_id then
        raise exception 'Kamu sedang memberi petunjuk';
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
        guesser_id = auth.uid(),
        revealed_word = v_word.word,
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
    v_ids uuid[];
    v_pos integer;
    v_next_giver uuid;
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
        select array_agg(user_id order by joined_at, user_id)
        into v_ids
        from public.lyndex_game_players
        where room_id = p_room;

        if coalesce(array_length(v_ids, 1), 0) < 2 then
            update public.lyndex_game_rooms
            set status = 'cancelled', updated_at = now()
            where id = p_room;
        else
            v_pos := coalesce(array_position(v_ids, v_room.clue_giver_id), 0);
            v_next_giver := v_ids[(v_pos % array_length(v_ids, 1)) + 1];

            select (v_room.word_position + 1) % count(*) into v_next_position
            from public.lyndex_game_words;

            update public.lyndex_game_rooms
            set status = 'playing',
                round = v_room.round + 1,
                word_position = v_next_position,
                clue_giver_id = v_next_giver,
                guesser_id = null,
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
    end if;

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
    v_remaining integer;
    v_ids uuid[];
    v_pos integer;
    v_next_giver uuid;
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

    select count(*) into v_remaining
    from public.lyndex_game_players
    where room_id = p_room;

    if v_remaining = 0 then
        update public.lyndex_game_rooms
        set status = 'cancelled', updated_at = now()
        where id = p_room;
    elsif v_room.status in ('playing', 'result') then
        if v_remaining < 2 then
            update public.lyndex_game_rooms
            set status = 'cancelled', updated_at = now()
            where id = p_room;
        elsif v_room.status = 'playing' and v_room.clue_giver_id = auth.uid() then
            select array_agg(user_id order by joined_at, user_id)
            into v_ids
            from public.lyndex_game_players
            where room_id = p_room;

            v_pos := coalesce(array_position(v_ids, v_room.clue_giver_id), 0);
            v_next_giver := v_ids[(v_pos % array_length(v_ids, 1)) + 1];

            update public.lyndex_game_rooms
            set clue_giver_id = v_next_giver,
                guesser_id = null,
                clue = null,
                clue_submitted_at = null,
                round_started_at = now(),
                round_ends_at = now() + interval '60 seconds',
                updated_at = now()
            where id = p_room;
        end if;
    else
        if v_room.host_id = auth.uid() then
            select user_id into v_new_host
            from public.lyndex_game_players
            where room_id = p_room
            order by joined_at asc, user_id asc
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

revoke all on function public.lyndex_game_room_json(uuid) from public, anon, authenticated;
grant execute on function public.join_game_room(uuid) to authenticated;
grant execute on function public.set_game_ready(uuid, boolean) to authenticated;
grant execute on function public.submit_game_guess(uuid, text) to authenticated;
grant execute on function public.next_game_round(uuid) to authenticated;
grant execute on function public.leave_game_room(uuid) to authenticated;

notify pgrst, 'reload schema';
