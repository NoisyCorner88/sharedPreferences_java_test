package com.halamanlogin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

public class DashboardActivity extends BaseActivity {
    private boolean asked, picking;
    private String exporting, exported;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        layout(R.layout.activity_dashboard);
        if (b != null) {
            asked = b.getBoolean("asked");
            picking = b.getBoolean("picking");
        }
        findViewById(R.id.menu_barang).setOnClickListener(v -> go(BarangActivity.class, false));
        findViewById(R.id.submit).setOnClickListener(v -> go(EditProfileActivity.class, false));
        findViewById(R.id.link).setOnClickListener(v -> {
            session.logout();
            go(LoginActivity.class, true);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        b.putBoolean("asked", asked);
        b.putBoolean("picking", picking);
        super.onSaveInstanceState(b);
    }

    @Override
    protected void onResume() {
        super.onResume();
        String[] p = db.profile(session.id());
        if (p == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }
        PhotoActivity.preview(this, p[3]);
        ((TextView) findViewById(R.id.profile)).setText(
                "Halo, " + p[0] + "!\n\nNama: " + p[0] + "\nEmail: " + p[1] + "\nUsername: " + p[2] + "\n\nStatus: Sesi aktif"
        );
        if (p[3] == null || picking) {
            return;
        }
        if (PublicPhoto.configured(this)) {
            exportPhoto(p[3]);
        } else if (!asked) {
            asked = true;
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Izin penyimpanan foto")
                    .setMessage("Pilih folder Prak Image Android (atau folder praktikum pilihan Anda), tekan Gunakan folder ini, lalu Izinkan. Subfolder project dibuat otomatis.")
                    .setPositiveButton("Lanjut", (d, w) -> {
                        picking = true;
                        PublicPhoto.choose(this);
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
        }
    }

    private void exportPhoto(String photo) {
        if (photo == null || photo.equals(exporting) || photo.equals(exported)) {
            return;
        }
        exporting = photo;
        worker.execute(() -> {
            try {
                PublicPhoto.export(this, photo);
                runOnUiThread(() -> {
                    exporting = null;
                    exported = photo;
                    if (!isFinishing() && !isDestroyed()) {
                        toast("Foto tersimpan di folder project");
                    }
                });
            } catch (Exception e) {
                android.util.Log.e("PublicPhoto", "Export failed", e);
                runOnUiThread(() -> {
                    exporting = null;
                    if (!isFinishing() && !isDestroyed()) {
                        new android.app.AlertDialog.Builder(this)
                                .setTitle("Ekspor foto gagal")
                                .setMessage(String.valueOf(e.getMessage()))
                                .setPositiveButton("Pilih ulang folder", (d, w) -> {
                                    picking = true;
                                    PublicPhoto.choose(this);
                                })
                                .setNegativeButton("Nanti", null)
                                .show();
                    }
                });
            }
        });
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PublicPhoto.PICK_FOLDER) {
            picking = false;
            if (result == RESULT_OK && data != null) {
                try {
                    PublicPhoto.remember(this, data);
                    exported = null;
                    String[] profile = db.profile(session.id());
                    if (profile != null) {
                        exportPhoto(profile[3]);
                    }
                } catch (Exception e) {
                    android.util.Log.e("PublicPhoto", "Permission failed", e);
                    toast("Izin folder gagal: " + e.getMessage());
                }
            }
        }
    }
}
