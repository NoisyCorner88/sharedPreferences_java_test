package com.halamanlogin;

import android.app.AlertDialog;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.NumberFormat;
import java.util.Locale;

public class BarangActivity extends BaseActivity {
    private long user;
    private LinearLayout daftar;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        layout(R.layout.activity_barang);
        daftar = findViewById(R.id.daftar_barang);
        findViewById(R.id.tambah_barang).setOnClickListener(v -> form(-1, "", "", "", ""));
        findViewById(R.id.kembali_barang).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        user = session.id();
        if (user < 0 || db.profile(user) == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }
        tampil();
    }

    private int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density + 0.5f);
    }

    // READ: membaca data milik pengguna aktif.
    private void tampil() {
        daftar.removeAllViews();
        try (Cursor c = db.bacaBarang(user)) {
            ((TextView) findViewById(R.id.jumlah_barang)).setText(c.getCount() + " barang");
            while (c.moveToNext()) {
                long id = c.getLong(c.getColumnIndexOrThrow("id"));
                String kode = c.getString(c.getColumnIndexOrThrow("kode"));
                String nama = c.getString(c.getColumnIndexOrThrow("nama"));
                int stok = c.getInt(c.getColumnIndexOrThrow("stok"));
                long harga = c.getLong(c.getColumnIndexOrThrow("harga"));

                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(16), dp(16), dp(16), dp(16));
                card.setBackgroundResource(R.drawable.inv_card);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.bottomMargin = dp(12);
                daftar.addView(card, lp);

                TextView code = label(kode, 12, 0xff6524a5, true);
                code.setBackgroundResource(R.drawable.inv_chip);
                code.setPadding(dp(9), dp(5), dp(9), dp(5));
                card.addView(code, new LinearLayout.LayoutParams(-2, -2));

                TextView title = label(nama, 20, 0xff241633, true);
                title.setPadding(0, dp(10), 0, dp(12));
                card.addView(title);

                LinearLayout stats = new LinearLayout(this);
                card.addView(stats);
                metric(stats, "STOK", stok + " unit");
                metric(stats, "HARGA / UNIT", "Rp " + NumberFormat.getIntegerInstance(new Locale("id", "ID")).format(harga));

                LinearLayout row = new LinearLayout(this);
                row.setPadding(0, dp(16), 0, 0);
                card.addView(row);

                Button edit = action("Edit", R.drawable.inv_edit, R.drawable.ic_edit, 0xff6524a5);
                LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, dp(48), 1);
                ep.rightMargin = dp(8);
                row.addView(edit, ep);

                Button hapus = action("Hapus", R.drawable.inv_delete, R.drawable.inv_trash, 0xffb91c1c);
                row.addView(hapus, new LinearLayout.LayoutParams(0, dp(48), 1));

                edit.setOnClickListener(v -> form(id, kode, nama, String.valueOf(stok), String.valueOf(harga)));
                hapus.setOnClickListener(v -> konfirmasi(id, nama));
            }
            if (c.getCount() == 0) {
                TextView empty = label("Belum ada barang\nTambahkan data pertama Anda.", 16, 0xff74677e, false);
                empty.setGravity(android.view.Gravity.CENTER);
                empty.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.inv_box, 0, 0);
                empty.setCompoundDrawablePadding(dp(12));
                empty.setPadding(dp(20), dp(32), dp(20), dp(32));
                empty.setBackgroundResource(R.drawable.inv_card);
                daftar.addView(empty);
            }
        }
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        return t;
    }

    private void metric(LinearLayout row, String title, String value) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
        col.addView(label(title, 11, 0xff74677e, true));
        col.addView(label(value, 16, 0xff241633, true));
    }

    private Button action(String text, int bg, int icon, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(color);
        b.setBackgroundResource(bg);
        b.setBackgroundTintList(null);
        b.setElevation(0);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setCompoundDrawablesWithIntrinsicBounds(icon, 0, 0, 0);
        b.setCompoundDrawablePadding(dp(6));
        return b;
    }

    // CREATE dan UPDATE menggunakan form yang sama.
    private void form(long id, String kode, String nama, String stok, String harga) {
        View view = getLayoutInflater().inflate(R.layout.form_barang, null);
        EditText k = view.findViewById(R.id.barang_kode);
        EditText n = view.findViewById(R.id.barang_nama);
        EditText s = view.findViewById(R.id.barang_stok);
        EditText h = view.findViewById(R.id.barang_harga);

        k.setText(kode);
        n.setText(nama);
        s.setText(stok);
        h.setText(harga);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(id < 0 ? "Tambah Barang" : "Edit Barang")
                .setView(view)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", null)
                .create();

        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xff6524a5);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xff74677e);
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String code = k.getText().toString().trim();
            String name = n.getText().toString().trim();
            if (code.isEmpty()) {
                k.setError("Kode wajib diisi");
                return;
            }
            if (name.isEmpty()) {
                n.setError("Nama wajib diisi");
                return;
            }
            int qty;
            long price;

            try {
                qty = Integer.parseInt(s.getText().toString().trim());
                if (qty < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                s.setError("Masukkan stok bilangan bulat nonnegatif");
                return;
            }

            try {
                price = Long.parseLong(h.getText().toString().trim());
                if (price < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                h.setError("Masukkan harga rupiah nonnegatif");
                return;
            }

            if (session.id() != user) {
                dialog.dismiss();
                finish();
                return;
            }
            try {
                boolean ok = id < 0
                        ? db.tambahBarang(user, code, name, qty, price) > 0
                        : db.ubahBarang(user, id, code, name, qty, price) == 1;
                if (!ok) {
                    toast("Data tidak ditemukan atau gagal disimpan");
                    return;
                }
                dialog.dismiss();
                tampil();
                toast("Data berhasil disimpan");
            } catch (SQLiteConstraintException e) {
                k.setError("Kode sudah digunakan atau data tidak valid");
            } catch (android.database.SQLException e) {
                toast("Gagal menyimpan data");
            }
        });
    }

    // DELETE: meminta konfirmasi sebelum menghapus.
    private void konfirmasi(long id, String nama) {
        AlertDialog confirm = new AlertDialog.Builder(this)
                .setTitle("Hapus Barang")
                .setMessage("Hapus " + nama + "?")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (d, w) -> {
                    if (session.id() != user) {
                        finish();
                        return;
                    }
                    try {
                        int count = db.hapusBarang(user, id);
                        tampil();
                        toast(count == 1 ? "Barang berhasil dihapus" : "Barang tidak ditemukan");
                    } catch (android.database.SQLException e) {
                        toast("Gagal menghapus barang");
                    }
                })
                .show();

        confirm.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(0xffb91c1c);
        confirm.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(0xff6524a5);
    }
}
