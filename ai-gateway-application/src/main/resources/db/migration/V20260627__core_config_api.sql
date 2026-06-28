create table if not exists system_tag (
    id bigserial primary key,
    name varchar(64) not null,
    purpose varchar(32) not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_system_tag_name_purpose unique (name, purpose)
);

create table if not exists system_tag_mapping (
    id bigserial primary key,
    module varchar(64) not null,
    purpose varchar(32) not null,
    ref_id bigint not null,
    tag_id bigint not null,
    update_key varchar(64) not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_system_tag_mapping_module_purpose_ref_tag unique (module, purpose, ref_id, tag_id)
);

create table if not exists ai_project (
    id bigserial primary key,
    key varchar(64) not null,
    name varchar(128) not null,
    display_name varchar(128),
    description text,
    default_scenario_key varchar(64),
    status smallint not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_project_key unique (key)
);

create table if not exists ai_scenario (
    id bigserial primary key,
    key varchar(64) not null,
    name varchar(128) not null,
    description text,
    default_workflow_key varchar(64),
    priority integer not null default 0,
    status smallint not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_scenario_key unique (key)
);

create table if not exists ai_skill (
    id bigserial primary key,
    key varchar(64) not null,
    name varchar(128) not null,
    type varchar(32) not null,
    version varchar(32) not null,
    content text not null,
    content_format varchar(32) not null,
    status smallint not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_skill_key unique (key)
);

create table if not exists ai_capability (
    id bigserial primary key,
    key varchar(64) not null,
    name varchar(128) not null,
    description text,
    risk_level varchar(16) not null,
    status smallint not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_capability_key unique (key)
);

create table if not exists ai_capability_resource_rel (
    id bigserial primary key,
    capability_id bigint not null,
    resource_type varchar(32) not null,
    resource_id bigint not null,
    priority integer not null default 0,
    required boolean not null default false,
    binding_config_json text,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_capability_resource unique (capability_id, resource_type, resource_id)
);

create table if not exists ai_project_scenario_rel (
    id bigserial primary key,
    project_id bigint not null,
    scenario_id bigint not null,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_project_scenario unique (project_id, scenario_id)
);

create table if not exists ai_scenario_capability_rel (
    id bigserial primary key,
    scenario_id bigint not null,
    capability_id bigint not null,
    priority integer not null default 0,
    create_time timestamp not null,
    update_time timestamp not null,
    constraint uk_ai_scenario_capability unique (scenario_id, capability_id)
);

comment on table system_tag is '系统标签字典';
comment on table system_tag_mapping is '系统标签映射';
comment on table ai_project is 'AI Gateway 项目配置';
comment on table ai_scenario is 'AI Gateway 场景配置';
comment on table ai_skill is 'AI Gateway Skill 配置';
comment on table ai_capability is 'AI Gateway 能力包';
comment on table ai_capability_resource_rel is 'AI Gateway 能力资源关系';
comment on table ai_project_scenario_rel is 'AI Gateway 项目场景关系';
comment on table ai_scenario_capability_rel is 'AI Gateway 场景能力关系';
