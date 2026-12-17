CREATE TABLE users (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL CHECK (length(trim(name)) BETWEEN 3 AND 120),
    email TEXT NOT NULL UNIQUE COLLATE NOCASE,
    password_hash TEXT NOT NULL,
    department TEXT,
    role TEXT NOT NULL CHECK (role IN ('FUNCIONARIO', 'ATENDENTE')),
    active INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    created_at INTEGER NOT NULL,
    CHECK (role <> 'FUNCIONARIO' OR department IS NOT NULL)
);

CREATE TABLE agent_invites (
    id INTEGER PRIMARY KEY,
    email TEXT COLLATE NOCASE NOT NULL,
    token_hash TEXT UNIQUE NOT NULL,
    created_by INTEGER NOT NULL REFERENCES users(id),
    created_at INTEGER NOT NULL,
    expires_at INTEGER NOT NULL,
    used_at INTEGER
);

CREATE TABLE tickets (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ticket_number TEXT GENERATED ALWAYS AS (printf('SD-%06d', id)) STORED UNIQUE,
    requester_id INTEGER NOT NULL REFERENCES users(id),
    assigned_agent_id INTEGER REFERENCES users(id),
    category TEXT NOT NULL,
    description TEXT NOT NULL CHECK (length(description) BETWEEN 1 AND 500),
    affected_employees INTEGER NOT NULL CHECK (affected_employees > 0),
    priority TEXT NOT NULL CHECK (priority IN ('NORMAL', 'URGENTE')),
    status TEXT NOT NULL CHECK (status IN ('AGUARDANDO', 'EM_ATENDIMENTO', 'RESOLVIDO')),
    created_at INTEGER NOT NULL,
    started_at INTEGER,
    resolved_at INTEGER,
    resolution_description TEXT CHECK (length(resolution_description) BETWEEN 1 AND 2000),
    resolved_by INTEGER REFERENCES users(id),
    CHECK (
        (status = 'AGUARDANDO' AND assigned_agent_id IS NULL AND started_at IS NULL AND resolved_at IS NULL
            AND resolution_description IS NULL AND resolved_by IS NULL) OR
        (status = 'EM_ATENDIMENTO' AND assigned_agent_id IS NOT NULL AND started_at IS NOT NULL
            AND started_at >= created_at AND resolved_at IS NULL
            AND resolution_description IS NULL AND resolved_by IS NULL) OR
        (status = 'RESOLVIDO' AND assigned_agent_id IS NOT NULL AND started_at IS NOT NULL AND started_at >= created_at
            AND resolved_at IS NOT NULL AND resolved_at >= started_at AND resolution_description IS NOT NULL
            AND resolved_by IS NOT NULL AND resolved_by = assigned_agent_id)
    )
);

CREATE TABLE attachments (
    id INTEGER PRIMARY KEY,
    ticket_id INTEGER NOT NULL REFERENCES tickets(id),
    uploaded_by INTEGER NOT NULL REFERENCES users(id),
    original_filename TEXT NOT NULL,
    storage_key TEXT NOT NULL UNIQUE,
    mime_type TEXT NOT NULL CHECK (mime_type IN ('image/png', 'image/jpeg')),
    file_size INTEGER NOT NULL CHECK (file_size BETWEEN 1 AND 5242880),
    attachment_type TEXT NOT NULL CHECK (attachment_type IN ('PROBLEMA', 'RESOLUCAO')),
    created_at INTEGER NOT NULL,
    content BLOB NOT NULL CHECK (length(content) = file_size),
    UNIQUE (ticket_id, attachment_type)
);

CREATE TABLE ticket_history (
    id INTEGER PRIMARY KEY,
    ticket_id INTEGER NOT NULL REFERENCES tickets(id),
    changed_by INTEGER NOT NULL REFERENCES users(id),
    previous_status TEXT CHECK (previous_status IN ('AGUARDANDO', 'EM_ATENDIMENTO', 'RESOLVIDO')),
    new_status TEXT NOT NULL CHECK (new_status IN ('AGUARDANDO', 'EM_ATENDIMENTO', 'RESOLVIDO')),
    created_at INTEGER NOT NULL
);

CREATE TABLE login_failures (email TEXT NOT NULL, failed_at INTEGER NOT NULL);

CREATE INDEX login_failures_window ON login_failures(failed_at, email);
CREATE INDEX tickets_requester ON tickets(requester_id, created_at);
CREATE INDEX tickets_status ON tickets(status, created_at);
CREATE INDEX tickets_priority ON tickets(priority, created_at);
CREATE INDEX tickets_category ON tickets(category, created_at);
CREATE INDEX tickets_agent ON tickets(assigned_agent_id);
CREATE INDEX users_department ON users(department);
CREATE INDEX history_ticket ON ticket_history(ticket_id, id);
