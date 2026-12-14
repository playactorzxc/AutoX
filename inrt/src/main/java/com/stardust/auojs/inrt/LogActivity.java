package com.stardust.auojs.inrt;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.MenuKt;

import com.stardust.auojs.inrt.autojs.AutoJs;
import com.stardust.auojs.inrt.launch.GlobalProjectLauncher;
import com.stardust.autojs.core.console.ConsoleImpl;
import com.stardust.autojs.core.console.ConsoleView;

import org.autojs.autoxjs.inrt.R;

import java.util.Iterator;

/**
 * 由 Kotlin {@code class LogActivity : AppCompatActivity()} + {@code companion object} 转换而来。
 */
public class LogActivity extends AppCompatActivity {

    public ConsoleImpl consoleImpl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupView();
        if (getIntent().getBooleanExtra(EXTRA_LAUNCH_SCRIPT, false)) {
            GlobalProjectLauncher.INSTANCE.launch(this);
        }
    }

    private void setupView() {
        setContentView(R.layout.activity_main);
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ConsoleView consoleView = findViewById(R.id.console);
        consoleImpl = AutoJs.getInstance().getGlobalConsole();
        consoleView.setConsole(consoleImpl);
        View inputContainer = consoleView.findViewById(R.id.input_container);
        inputContainer.setVisibility(View.GONE);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.settings:
                startActivity(new Intent(this, SettingsActivity.class));
                break;
            case R.id.rerun:
                GlobalProjectLauncher.INSTANCE.stop();
                GlobalProjectLauncher.INSTANCE.launch(this);
                break;
            case R.id.clear:
                consoleImpl.clear();
                break;
            case R.id.stop:
                GlobalProjectLauncher.INSTANCE.stop();
                break;
            default:
                break;
        }
        return true;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        Iterator<MenuItem> iterator = MenuKt.iterator(menu);
        while (iterator.hasNext()) {
            MenuItem item = iterator.next();
            Drawable icon = item.getIcon();
            if (icon != null) {
                Drawable drawable = DrawableCompat.wrap(icon);
                DrawableCompat.setTint(drawable, ContextCompat.getColor(this, android.R.color.white));
                item.setIcon(drawable);
            }
        }
        return true;
    }

    public static final String EXTRA_LAUNCH_SCRIPT = "launch_script";

    public static final Companion Companion = new Companion();

    public static final class Companion {

        private Companion() {
        }

        public static String getEXTRA_LAUNCH_SCRIPT() {
            return EXTRA_LAUNCH_SCRIPT;
        }
    }
}
