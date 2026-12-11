package com.halamanlogin;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    public DatabaseHelper(Context c) {
        super(c, "db_authentication.db", null, 3);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, nama TEXT NOT NULL, email TEXT NOT NULL COLLATE NOCASE UNIQUE, username TEXT NOT NULL COLLATE NOCASE UNIQUE, password_hash TEXT NOT NULL, photo TEXT)");
        createBarang(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN photo TEXT");
        }
        if (oldVersion < 3) {
            createBarang(db);
        }
    }

    private ContentValues values(String nama, String email, String username) {
        ContentValues v = new ContentValues();
        v.put("nama", nama);
        v.put("email", email);
        v.put("username", username);
        return v;
    }

    public boolean emailExists(String email) {
        return exists("email", email);
    }

    public boolean usernameExists(String username) {
        return exists("username", username);
    }

    private boolean exists(String column, String value) {
        try (Cursor c = getReadableDatabase().query("users", new String[]{"id"}, column + "=?",
                new String[]{value}, null, null, null, "1")) {
            return c.moveToFirst();
        }
    }

    public long register(String nama, String email, String username, String password, String photo) {
        ContentValues v = values(nama, email, username);
        v.put("password_hash", PasswordHelper.hash(password));
        v.put("photo", photo);
        return getWritableDatabase().insert("users", null, v);
    }

    public long login(String username, String password) {
        try (Cursor c = getReadableDatabase().query("users", new String[]{"id", "password_hash"},
                (username.contains("@") ? "email=?" : "username=?"),
                new String[]{username}, null, null, null)) {
            if (c.moveToFirst()) {
                return PasswordHelper.verify(password, c.getString(1)) ? c.getLong(0) : -1;
            }
        }
        if (username.contains("@")) {
            try (Cursor c = getReadableDatabase().query("users", new String[]{"id", "password_hash"},
                    "username=?", new String[]{username}, null, null, null)) {
                if (c.moveToFirst() && PasswordHelper.verify(password, c.getString(1))) {
                    return c.getLong(0);
                }
            }
        }
        return -1;
    }

    public String[] profile(long id) {
        try (Cursor c = getReadableDatabase().query("users", new String[]{"nama", "email", "username", "photo"},
                "id=?", new String[]{String.valueOf(id)}, null, null, null)) {
            if (c.moveToFirst()) {
                return new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3)};
            }
        }
        return null;
    }

    public boolean update(long id, String nama, String email, String username, String photo) {
        ContentValues v = values(nama, email, username);
        v.put("photo", photo);
        try {
            return getWritableDatabase().update("users", v, "id=?", new String[]{String.valueOf(id)}) == 1;
        } catch (SQLiteConstraintException e) {
            return false;
        }
    }

    private void createBarang(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE barang (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL REFERENCES users(id), kode TEXT NOT NULL COLLATE NOCASE, nama TEXT NOT NULL, stok INTEGER NOT NULL CHECK(stok >= 0), harga INTEGER NOT NULL CHECK(harga >= 0), UNIQUE(user_id,kode))");
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    private ContentValues barangValues(long user, String kode, String nama, int stok, long harga) {
        ContentValues v = new ContentValues();
        v.put("user_id", user);
        v.put("kode", kode);
        v.put("nama", nama);
        v.put("stok", stok);
        v.put("harga", harga);
        return v;
    }

    public long tambahBarang(long user, String kode, String nama, int stok, long harga) {
        return getWritableDatabase().insertOrThrow("barang", null, barangValues(user, kode, nama, stok, harga));
    }

    public Cursor bacaBarang(long user) {
        return getReadableDatabase().query("barang", null, "user_id=?",
                new String[]{String.valueOf(user)}, null, null, "id DESC");
    }

    public int ubahBarang(long user, long id, String kode, String nama, int stok, long harga) {
        return getWritableDatabase().update("barang", barangValues(user, kode, nama, stok, harga),
                "id=? AND user_id=?", new String[]{String.valueOf(id), String.valueOf(user)});
    }

    public int hapusBarang(long user, long id) {
        return getWritableDatabase().delete("barang", "id=? AND user_id=?",
                new String[]{String.valueOf(id), String.valueOf(user)});
    }
}
