INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('owner',  'org:view'),
    ('owner',  'org:delete'),
    ('owner',  'member:view'),
    ('owner',  'member:add'),
    ('owner',  'member:remove'),
    ('owner',  'resource:read'),
    ('owner',  'resource:write'),
    ('owner',  'resource:delete'),

    ('admin',  'org:view'),
    ('admin',  'member:view'),
    ('admin',  'member:add'),
    ('admin',  'member:remove'),
    ('admin',  'resource:read'),
    ('admin',  'resource:write'),
    ('admin',  'resource:delete'),

    ('member', 'org:view'),
    ('member', 'member:view'),
    ('member', 'resource:read'),
    ('member', 'resource:write'),

    ('viewer', 'org:view'),
    ('viewer', 'member:view'),
    ('viewer', 'resource:read')
) AS m(role_name, permission_name)
JOIN roles r ON r.name = m.role_name
JOIN permissions p ON p.name = m.permission_name;