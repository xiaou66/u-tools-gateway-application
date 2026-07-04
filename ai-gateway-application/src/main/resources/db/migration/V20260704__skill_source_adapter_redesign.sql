-- Skill Source Adapter 破坏式重构。
-- 该迁移移除旧 ai_skill CRUD 结构，并重建来源、条目、快照、安装项与本地覆盖表。

delete from ai_capability_resource_rel where resource_type = 'SKILL';

drop table if exists ai_skill_draft_file cascade;
drop table if exists ai_skill_draft cascade;
drop table if exists ai_skill_execution_policy cascade;
drop table if exists ai_installed_skill_file_override cascade;
drop table if exists ai_skill_file_snapshot cascade;
drop table if exists ai_skill_update_apply cascade;
drop table if exists ai_skill_update_check cascade;
drop table if exists ai_skill_snapshot cascade;
drop table if exists ai_skill_entry cascade;
drop table if exists ai_skill_source_scan_report cascade;
drop table if exists ai_installed_skill cascade;
drop table if exists ai_skill_source cascade;
drop table if exists ai_skill cascade;

create table ai_skill_source (
    id bigserial primary key,
    source_key varchar(128) not null,
    name varchar(128) not null,
    source_type varchar(32) not null,
    repo_url varchar(512) not null,
    branch_or_tag varchar(128) not null,
    current_commit_sha varchar(64),
    latest_commit_sha varchar(64),
    manifest_type varchar(32) not null,
    manifest_path varchar(256),
    adapter_type varchar(32) not null,
    scan_status varchar(32) not null,
    last_scan_report_id bigint,
    last_checked_at timestamp,
    status smallint not null default 1,
    create_time timestamp not null default current_timestamp,
    update_time timestamp not null default current_timestamp,
    constraint uk_ai_skill_source_key unique (source_key)
);

create table ai_skill_source_scan_report (
    id bigserial primary key,
    source_id bigint not null references ai_skill_source(id) on delete cascade,
    commit_sha varchar(64) not null,
    adapter_type varchar(32) not null,
    manifest_type varchar(32) not null,
    manifest_path varchar(256),
    valid_entry_count integer not null default 0,
    invalid_entry_count integer not null default 0,
    warning_count integer not null default 0,
    report_json text not null,
    create_time timestamp not null default current_timestamp
);

alter table ai_skill_source
    add constraint fk_ai_skill_source_last_report
    foreign key (last_scan_report_id) references ai_skill_source_scan_report(id);

create table ai_skill_entry (
    id bigserial primary key,
    source_id bigint not null references ai_skill_source(id) on delete cascade,
    entry_key varchar(256) not null,
    relative_path varchar(512) not null,
    name varchar(128) not null,
    description text,
    declared_version varchar(64),
    metadata_quality varchar(32) not null,
    issue_status varchar(32) not null,
    issue_summary varchar(512),
    latest_snapshot_id bigint,
    installed_skill_id bigint,
    update_status varchar(32) not null,
    status smallint not null default 1,
    create_time timestamp not null default current_timestamp,
    update_time timestamp not null default current_timestamp,
    constraint uk_ai_skill_entry_source_key unique (source_id, entry_key)
);

create table ai_skill_snapshot (
    id bigserial primary key,
    source_id bigint references ai_skill_source(id) on delete cascade,
    entry_id bigint references ai_skill_entry(id) on delete cascade,
    commit_sha varchar(64),
    directory_hash varchar(128) not null,
    source_tree_hash varchar(128) not null,
    main_file_hash varchar(128) not null,
    snapshot_origin varchar(32) not null,
    base_snapshot_id bigint,
    snapshot_note varchar(512),
    created_by bigint,
    skill_name varchar(128) not null,
    skill_description text,
    declared_version varchar(64),
    file_count integer not null,
    snapshot_status varchar(32) not null,
    parse_error text,
    create_time timestamp not null default current_timestamp,
    constraint uk_ai_skill_snapshot_entry_commit unique (entry_id, commit_sha)
);

alter table ai_skill_entry
    add constraint fk_ai_skill_entry_latest_snapshot
    foreign key (latest_snapshot_id) references ai_skill_snapshot(id);

create table ai_skill_file_snapshot (
    id bigserial primary key,
    snapshot_id bigint not null references ai_skill_snapshot(id) on delete cascade,
    relative_path varchar(512) not null,
    content_hash varchar(128) not null,
    size_bytes bigint not null,
    content_type varchar(64) not null,
    storage_type varchar(32) not null,
    text_content text,
    blob_ref varchar(512),
    executable boolean not null default false,
    ignored boolean not null default false,
    ignore_reason varchar(128),
    runtime_included boolean not null default false,
    hash_role varchar(32) not null,
    create_time timestamp not null default current_timestamp,
    constraint uk_ai_skill_file_snapshot_path unique (snapshot_id, relative_path)
);

create table ai_installed_skill (
    id bigserial primary key,
    skill_key varchar(256) not null,
    name varchar(128) not null,
    type varchar(32),
    content_format varchar(32),
    origin_type varchar(32) not null,
    edit_mode varchar(32),
    source_id bigint references ai_skill_source(id) on delete set null,
    entry_id bigint references ai_skill_entry(id) on delete set null,
    snapshot_id bigint not null references ai_skill_snapshot(id),
    previous_snapshot_id bigint references ai_skill_snapshot(id),
    custom_base_snapshot_id bigint references ai_skill_snapshot(id),
    main_file_path varchar(512) not null default 'SKILL.md',
    local_status varchar(32) not null,
    update_status varchar(32) not null,
    last_applied_at timestamp,
    last_rollback_at timestamp,
    status smallint not null default 1,
    create_time timestamp not null default current_timestamp,
    update_time timestamp not null default current_timestamp,
    constraint uk_ai_installed_skill_key unique (skill_key)
);

alter table ai_skill_entry
    add constraint fk_ai_skill_entry_installed
    foreign key (installed_skill_id) references ai_installed_skill(id);

create table ai_installed_skill_file_override (
    id bigserial primary key,
    installed_skill_id bigint not null references ai_installed_skill(id) on delete cascade,
    relative_path varchar(512) not null,
    base_snapshot_id bigint not null references ai_skill_snapshot(id),
    base_content_hash varchar(128) not null,
    override_content_hash varchar(128) not null,
    content_type varchar(64) not null,
    text_content text not null,
    create_time timestamp not null default current_timestamp,
    update_time timestamp not null default current_timestamp,
    constraint uk_ai_installed_skill_file_override unique (installed_skill_id, relative_path)
);

create table ai_skill_update_check (
    id bigserial primary key,
    source_id bigint not null references ai_skill_source(id) on delete cascade,
    from_commit_sha varchar(64),
    to_commit_sha varchar(64) not null,
    scan_report_id bigint references ai_skill_source_scan_report(id),
    status varchar(32) not null,
    summary_json text not null,
    create_time timestamp not null default current_timestamp
);

create table ai_skill_update_apply (
    id bigserial primary key,
    source_id bigint references ai_skill_source(id) on delete cascade,
    target_commit_sha varchar(64),
    operation_type varchar(32) not null,
    operator_id bigint,
    from_snapshot_id bigint references ai_skill_snapshot(id),
    to_snapshot_id bigint references ai_skill_snapshot(id),
    apply_status varchar(32) not null,
    selected_entries_json text,
    result_json text not null,
    error_message text,
    create_time timestamp not null default current_timestamp
);

create index idx_ai_skill_entry_source_id on ai_skill_entry(source_id);
create index idx_ai_skill_snapshot_entry_id on ai_skill_snapshot(entry_id);
create index idx_ai_skill_file_snapshot_snapshot_id on ai_skill_file_snapshot(snapshot_id);
create index idx_ai_installed_skill_entry_id on ai_installed_skill(entry_id);
