package com.antigravity.halamanlogin;

import android.os.Bundle;

public class LoginActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        layout(R.layout.activity_login);

        findViewById(R.id.link).setOnClickListener(v -> go(RegisterActivity.class, false));
        findViewById(R.id.submit).setOnClickListener(v -> {
            String u = value(R.id.username);
            String p = password(R.id.password);
            if (u.isEmpty() || p.isEmpty()) {
                toast("Isi username atau email dan password");
                return;
            }
            task(v, () -> {
                long id = db.login(u, p);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    if (id > 0) {
                        session.login(id);
                        toast("Login berhasil");
                        go(DashboardActivity.class, true);
                    } else {
                        toast("Username/email atau password salah");
                    }
                });
            });
        });
    }
}
