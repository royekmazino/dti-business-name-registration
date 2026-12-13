/**
 * Local plain-text file storage using BufferedWriter/BufferedReader (no database).
 *
 * <p>{@code AppDatabase} is the in-memory container (all users and applications);
 * {@code DataStore} saves/loads it to {@code data/dti-data.txt} — one record per
 * line (USER / APPLICATION / PAYMENT / CERTIFICATE), fields escaped so any text
 * survives, passwords only as salted hashes. Accounts and applications persist
 * across restarts. See {@code DataStore} for the format and file-location rules.</p>
 */
package com.dti.registration.data;
