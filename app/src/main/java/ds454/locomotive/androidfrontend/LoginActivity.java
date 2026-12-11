package ds454.locomotive.androidfrontend;

import ds454.locomotive.generated.grpc.problem.Problem;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import android.widget.Button;
import android.widget.EditText;

import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.androidfrontend.data.SessionTokenManager;
import ds454.locomotive.androidfrontend.util.Result;

import ds454.locomotive.generated.grpc.LoginRequest;
import ds454.locomotive.generated.grpc.AuthGrpc;

/*
    Login Activity:

    Screen Click Through:
    - Traveled to via Landing or Sign Up page
    - Can go to Sign Up or (using log in info) to Home Page

    Functionality:
    - Takes in login info (username and password) from user)
    - Sends info to verify user and get user details

    TODO: IMPORTANT!!! how to interact with grpc stuff

        import io.grpc.ManagedChannel;
        import io.grpc.okhttp.OkHttpChannelBuilder;

        ManagedChannel c = OkHttpChannelBuilder.forAddress("127.0.0.1", 8000).build();

        //send this
        var loginRequest = ds454.locomotive.generated.grpc.LoginRequest.newBuilder().setUsername("user").setPassword("passwd").setDeviceType("android").build();

        //received response
        var loginResponse = ds454.locomotive.generated.grpc.LoginResponse.newBuilder().build();

        var sessionToken = loginResponse.getSessionToken();

 */

public class LoginActivity extends AppCompatActivity implements View.OnClickListener {

    // Declare Buttons
    private Button SignupButton;

    private AuthGrpc.AuthBlockingStub auth;
    private EditText UsernameTextEntry;
    private EditText PasswordTextEntry;
    private View LoginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Get the managed channel
        auth = AuthGrpc.newBlockingStub(LocomotiveManagedChannel.get());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        //Initialize Buttons
        SignupButton = findViewById(R.id.SignupButton);

        UsernameTextEntry = findViewById(R.id.UsernameTextEntry);
        PasswordTextEntry = findViewById(R.id.PasswordTextEntry);

        LoginButton = findViewById(R.id.loginButton);

        //Set up listener
        SignupButton.setOnClickListener(this);
        LoginButton.setOnClickListener(this);
    }


    //Watches Button Clicks
    @Override
    public void onClick(View v){
        //grab id of clicked button
        int id = v.getId();

        //If sign up, go to sign up page
        if (id == R.id.SignupButton){
            startActivity(new Intent(LoginActivity.this , SignupActivity.class));
        }

        if (id == R.id.loginButton) {
            // Call our login helper function
            var result = login(
                    UsernameTextEntry.getText().toString(),
                    PasswordTextEntry.getText().toString());

            // If the call failed:
            if (result.isFailure()) {

                // Clear the password field
                PasswordTextEntry.getText().clear();

                // Tell the user what the problem was
                switch (result.getFailure().getProblem()) {
                    case InvalidUsernamePassword:
                        UsernameTextEntry.setError("Incorrect username or password");

                    case ServerError:
                    default:
                        UsernameTextEntry.setError(result.getFailure().getMessage());
                }
            }
            // If the call succeeded:
            else if (result.isSuccess()) {
                // Save the session token to the app's context.
                // It's important to mention that you shouldn't need to
                // load the session token ever, since it automatically gets
                // added to each outgoing request.
                var sessionToken = result.getSuccess();
                SessionTokenManager.saveSessionToken(sessionToken);

                // Go to the homepage and clear the screen stack
                var toHomePage = new Intent(LoginActivity.this, HomeActivity.class);
                toHomePage.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(toHomePage);
            }
        }
    }

    // Use a helper function rather than calling it directly in onClick so it's easier to move if needed later on
    private Result<String, Problem> login(String username, String password) {

        // We need to build the request first.
        LoginRequest request = LoginRequest.newBuilder()
                // Set the username to send in the request
                .setUsername(username)

                // Set the password to send in the request
                .setPassword(password)

                // Set the device name so this session can be recognized in the sessions list
                .setDeviceType(getDeviceName())
                .build();

        // Here is the request. No building HTTP requests, no HTTP helper methods, no
        // loading username and password from storage for each request, no try catch around
        // each request.
        var response = auth.login(request);


        // If it has the session token, we return success
        if (response.hasSessionToken()) {
            return Result.success(response.getSessionToken());
        }

        // Otherwise, we return failure
        return Result.failure(response.getProblem());
    }

    // The name the user gave this device (e.g. "Andrew's Pixel"), or the manufacturer
    // and model if it doesn't have one
    private String getDeviceName() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            var name = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME);
            if (name != null && !name.trim().isEmpty()) {
                return name;
            }
        }

        var model = Build.MODEL;
        var manufacturer = Build.MANUFACTURER;
        // Some models already start with the manufacturer, like "Google Pixel 8"
        if (model.toLowerCase().startsWith(manufacturer.toLowerCase())) {
            return model;
        }
        return manufacturer + " " + model;
    }

}