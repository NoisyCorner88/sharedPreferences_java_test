package com.antigravity.halamanlogin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.UriPermission;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class PublicPhoto {
    public static final int PICK_FOLDER = 301;
    private static final String PROJECT = "SharePreferenceSQLite";

    public static void choose(Activity a) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        a.startActivityForResult(i, PICK_FOLDER);
    }

    public static void remember(Activity a, Intent data) throws Exception {
        Uri uri = data.getData();
        String id = DocumentsContract.getTreeDocumentId(uri);
        if (id == null || id.isEmpty()) {
            throw new IOException("Folder tidak valid");
        }
        a.getContentResolver().takePersistableUriPermission(
                uri,
                data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        );
        a.getSharedPreferences("PhotoStorage", 0).edit().putString("tree", uri.toString()).apply();
        if (!configured(a)) {
            throw new IOException("Izin baca/tulis tidak diberikan");
        }
    }

    public static boolean configured(Context c) {
        String saved = c.getSharedPreferences("PhotoStorage", 0).getString("tree", null);
        if (saved == null) {
            return false;
        }
        for (UriPermission p : c.getContentResolver().getPersistedUriPermissions()) {
            if (p.getUri().toString().equals(saved) && p.isWritePermission() && p.isReadPermission()) {
                return true;
            }
        }
        return false;
    }

    private static Uri child(Context c, Uri tree, Uri parent, String name) throws IOException {
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent));
        try (Cursor cur = c.getContentResolver().query(
                children,
                new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME},
                null, null, null)) {
            if (cur == null) {
                throw new IOException("Folder tidak dapat dibaca");
            }
            while (cur.moveToNext()) {
                if (name.equals(cur.getString(1))) {
                    return DocumentsContract.buildDocumentUriUsingTree(tree, cur.getString(0));
                }
            }
        }
        return null;
    }

    public static void export(Context c, String name) throws Exception {
        if (name == null) {
            return;
        }
        String saved = c.getSharedPreferences("PhotoStorage", 0).getString("tree", null);
        if (saved == null) {
            throw new IOException("Folder belum dipilih");
        }
        Uri tree = Uri.parse(saved);
        Uri root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        Uri dir = DocumentsContract.getTreeDocumentId(tree).endsWith("/" + PROJECT)
                || DocumentsContract.getTreeDocumentId(tree).endsWith(":" + PROJECT)
                ? root
                : child(c, tree, root, PROJECT);

        if (dir == null) {
            dir = DocumentsContract.createDocument(
                    c.getContentResolver(), root, DocumentsContract.Document.MIME_TYPE_DIR, PROJECT);
        }
        if (dir == null) {
            throw new IOException("Gagal membuat folder project");
        }
        Uri dest = child(c, tree, dir, name);
        boolean created = dest == null;
        if (created) {
            dest = DocumentsContract.createDocument(c.getContentResolver(), dir, "image/jpeg", name);
        }
        if (dest == null) {
            throw new IOException("Gagal membuat file");
        }
        try (InputStream in = c.openFileInput(name);
             OutputStream out = c.getContentResolver().openOutputStream(dest, "w")) {
            if (out == null) {
                throw new IOException("Gagal membuka file");
            }
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
        } catch (Exception e) {
            if (created) {
                try {
                    DocumentsContract.deleteDocument(c.getContentResolver(), dest);
                } catch (Exception ignored) {
                }
            }
            throw e;
        }
    }
}
