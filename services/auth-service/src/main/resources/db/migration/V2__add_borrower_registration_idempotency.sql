-- V2: Add idempotency support for borrower registration.
-- Preserve the existing users and OTP tables.

CREATE TABLE auth.borrower_registrations (
                                             registration_id UUID PRIMARY KEY,

                                             user_id BIGINT NOT NULL UNIQUE,

                                             email VARCHAR(150) NOT NULL,

                                             request_fingerprint CHAR(64) NOT NULL,

                                             created_at TIMESTAMP WITH TIME ZONE NOT NULL
                                                 DEFAULT CURRENT_TIMESTAMP,

                                             CONSTRAINT fk_borrower_registrations_user
                                                 FOREIGN KEY (user_id)
                                                     REFERENCES auth.users(id)
);
