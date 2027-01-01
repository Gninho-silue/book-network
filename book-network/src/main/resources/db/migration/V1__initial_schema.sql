-- Schema previously created by Hibernate. Existing databases are marked as being at this version.

create sequence _user_seq increment by 50;
create sequence role_seq increment by 50;
create sequence token_seq increment by 50;
create sequence book_seq increment by 50;
create sequence book_transaction_history_seq increment by 50;
create sequence feedback_seq increment by 50;

create table _user (
    id                 integer primary key,
    firstname          varchar(255),
    lastname           varchar(255),
    date_of_birth      date,
    email              varchar(255) unique,
    password           varchar(255),
    account_locked     boolean      not null,
    enable             boolean      not null,
    create_date        timestamp(6) not null,
    last_modified_date timestamp(6)
);

create table role (
    id                 integer primary key,
    name               varchar(255) unique,
    create_date        timestamp(6) not null,
    last_modified_date timestamp(6)
);

create table _user_roles (
    users_id integer not null references _user (id),
    roles_id integer not null references role (id)
);

create table token (
    id           integer primary key,
    token        varchar(255) unique,
    create_at    timestamp(6),
    expired_at   timestamp(6),
    validated_at timestamp(6),
    user_id      integer not null references _user (id)
);

create table book (
    id               integer primary key,
    title            varchar(255),
    author_name      varchar(255),
    isbn             varchar(255),
    synopsis         varchar(255),
    book_cover       varchar(255),
    archived         boolean      not null,
    shareable        boolean      not null,
    owner_id         integer references _user (id),
    created_date     timestamp(6) not null,
    updated_date     timestamp(6),
    created_by       integer      not null,
    last_modified_by integer
);

create table book_transaction_history (
    id                integer primary key,
    book_id           integer references book (id),
    user_id           integer references _user (id),
    returned          boolean      not null,
    returned_approved boolean      not null,
    created_date      timestamp(6) not null,
    updated_date      timestamp(6),
    created_by        integer      not null,
    last_modified_by  integer
);

create table feedback (
    id               integer primary key,
    note             double precision,
    comment          varchar(255),
    book_id          integer references book (id),
    created_date     timestamp(6) not null,
    updated_date     timestamp(6),
    created_by       integer      not null,
    last_modified_by integer
);
