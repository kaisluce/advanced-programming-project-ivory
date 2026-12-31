-- ADR 0001 (EF-AUTH-09): settings of the single-use sign-in link sent by e-mail.
INSERT INTO app_settings (setting_key, setting_value, value_type, unit, description) VALUES
    ('token.mfa.validity.minutes',        '10', 'INTEGER', 'minutes', 'EF-AUTH-09: validity of the sign-in link sent by e-mail'),
    ('token.mfa.max-attempts',            '5',  'INTEGER', NULL,      'EF-AUTH-09: wrong tokens before the pending sign-in is dropped'),
    ('token.mfa.resend.cooldown.seconds', '60', 'INTEGER', 'seconds', 'EF-AUTH-09: minimum delay between two sign-in e-mails');
