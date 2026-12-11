package ds454.locomotive.androidfrontend.activities;

import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import ds454.locomotive.androidfrontend.R;
import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;

public class AuthActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);
    }
}
