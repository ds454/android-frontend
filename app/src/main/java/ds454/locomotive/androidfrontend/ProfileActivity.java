package ds454.locomotive.androidfrontend;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;


import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.generated.grpc.UserServiceGrpc;
import ds454.locomotive.generated.grpc.GetThisUserRequest;
import ds454.locomotive.generated.grpc.GetThisUserResponse;
import ds454.locomotive.generated.grpc.UpdateUserRequest;
import ds454.locomotive.generated.grpc.UpdateUserResponse;
import ds454.locomotive.generated.grpc.LocomotiveUserInformation;
import io.grpc.StatusRuntimeException;

public class ProfileActivity extends AppCompatActivity implements View.OnClickListener{

    //Image buttons (profile & hamburger menu stuff)
    private ImageButton profileButton;
    private ImageButton hamburgerButton;
    private DrawerLayout drawerLayout;
    private NavigationView dropDownMenu;


    //Backend Connection
    private UserServiceGrpc.UserServiceBlockingStub stub;

    //Logged in user info
    private LocomotiveUserInformation curUser;
    //Thread for backend requests (found way to make it not freeze frontend UI)
    private final ExecutorService exe = Executors.newSingleThreadExecutor();




    //Profile Text and Edit button
    private TextView usernameText;
    private TextView steamIDText;
    private Button editButton;




    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        //Get user service
        stub = UserServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());

        //Initialize Buttons (and hamburger drawer/drop downs)
        profileButton = findViewById(R.id.profileButton);
        hamburgerButton = findViewById(R.id.hamburgerButton);
        drawerLayout = findViewById(R.id.drawerLayout);
        dropDownMenu = findViewById(R.id.dropDown);

        //Intialize Profile Specific text and button
        usernameText = findViewById(R.id.UsernameText);
        steamIDText = findViewById(R.id.SteamIDText);
        editButton = findViewById(R.id.EditButton);


        //Call log in info helper (for clarity)
        fillUserInfo();

        //On Click Listeners
        profileButton.setOnClickListener(this);
        hamburgerButton.setOnClickListener(this);
        drawerLayout.setOnClickListener(this);
        dropDownMenu.setOnClickListener(this);
        editButton.setOnClickListener(this);

        //Drop down menu specific item listener
        dropDownMenu.setNavigationItemSelectedListener(item -> {

            //grab id of item selected
            int picked = item.getItemId();

            if (picked == R.id.dropDownHome){
                startActivity(new Intent(ProfileActivity.this, HomeActivity.class));
            }
            else if (picked == R.id.dropDownComps){
                startActivity(new Intent(ProfileActivity.this, CompsActivity.class));
            }
            else if (picked == R.id.dropDownFriends){
                startActivity(new Intent(ProfileActivity.this, FriendsActivity.class));
            } else if (picked == R.id.dropDownProfile){
                // Already here
                // startActivity(new Intent(ProfileActivity.this, ProfileActivity.class));
            }
            else if (picked == R.id.dropDownAuth) {
                startActivity(new Intent(ProfileActivity.this, AuthActivity.class));
            }

            //close drawer
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });

    }

    @Override
    public void onClick(View v) {
        //grab id of clicked button
        int id = v.getId();

        //If sign up, go to sign up page
        if (id == R.id.profileButton){
            // Already here
            // startActivity(new Intent(ProfileActivity.this, ProfileActivity.class));
        }
        else if (id == R.id.hamburgerButton) {

            //open drawer
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        }
        else if (id == R.id.EditButton) {
            //Acitvates popup helper function
            editPopup();
        }
    }





    //Fill in user info helper function:
    private void fillUserInfo(){

        try {
            //Executor so UI doesn't freeze
            exe.execute(() -> {

                // Build backend request
                GetThisUserRequest request = GetThisUserRequest.newBuilder().build();

                // Request backend
                GetThisUserResponse response = stub.getThisUser(request);

                //check for success
                if (response.hasUserInfo()) {

                    curUser = response.getUserInfo();

                    //update UI on main
                    runOnUiThread(() -> {
                        //set username and steamID
                        usernameText.setText("Username: " + curUser.getUsername());
                        steamIDText.setText("Steam ID: " + curUser.getSteamAccountId());
                    });

                    //if problem, display error on toast
                } else if (response.hasProblem()) {

                    runOnUiThread(() -> {
                        Toast.makeText(this, response.getProblem().getMessage(), Toast.LENGTH_LONG).show();
                    });
                }

            });

        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't load profile: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }





    //edit profile information popup
    private void editPopup() {

        //ensure user info has loaded
        if(curUser == null){
            //display error toast
            Toast.makeText(this, "User information is loading", Toast.LENGTH_SHORT).show();
            //exit
            return;
        }

        //format a popup layout
        LinearLayout popUpFormat = new LinearLayout(this);
        popUpFormat.setOrientation(LinearLayout.VERTICAL);
        popUpFormat.setPadding(40,20,40,10);

        //editable text
        EditText usernameInput = new EditText(this);
        usernameInput.setHint("Username");
        usernameInput.setText(curUser.getUsername());
        EditText passwordInput = new EditText(this);
        passwordInput.setHint("Password");

        popUpFormat.addView(usernameInput);
        popUpFormat.addView(passwordInput);

        //Create popUp (alert dialog
        AlertDialog popUp = new AlertDialog.Builder(this)
                .setTitle("Edit Profile")
                .setView(popUpFormat)
                .setNegativeButton("Cancel", (d,w)->{
                    //closes without saving
                })
                .setPositiveButton("Save", null)
                .create();

        //Set listener for pos/save
        popUp.setOnShowListener(d->{

            popUp.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v-> {
                //get new/edited username and password
                String newUsername = usernameInput.getText().toString().trim();
                String newPassword = passwordInput.getText().toString();

                //If username field is empty, error
                if(newUsername.isEmpty()){
                    usernameInput.setError("Username is empty");
                    return;
                }

                //New: backend wipes password if none entered (and past cant be called)
                //so for now, force them to input a password
                if(newPassword.isEmpty()){
                    passwordInput.setError("Enter your password (current or new)");
                    return;
                }

                //call update user helper
                updateUser(newUsername, newPassword);

                popUp.dismiss();

            });

        });

        //display popUp
        popUp.show();

    }





    //send updated user information to backend helper
    private void updateUser(String username, String password) {

        try {
            //executor
            exe.execute(() -> {

                //build update request
                UpdateUserRequest request = ds454.locomotive.generated.grpc.UpdateUserRequest.newBuilder()
                        //set new (and old) user info
                        .setUsername(username)
                        .setPassword(password)
                        .setSteamAccountName(curUser.getSteamAccountName())
                        .setSteamAccountId(curUser.getSteamAccountId())
                        .build();

                //send request
                UpdateUserResponse response = stub.updateUser(request);

                //check for success/response
                if (response.hasUserInfo()) {

                    //save updated info
                    curUser = response.getUserInfo();

                    //update info on screen
                    runOnUiThread(() -> {

                        usernameText.setText("Username: " + curUser.getUsername());
                        steamIDText.setText("Steam ID: " + curUser.getSteamAccountId());

                        //toast to show success
                        Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();

                    });

                    //if problem
                } else if (response.hasProblem()) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, response.getProblem().getMessage(), Toast.LENGTH_LONG).show();
                    });
                }

            });
        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't update profile: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }

    //Clean up executor
    @Override
    protected void onDestroy(){
        super.onDestroy();
        exe.shutdownNow();
    }

}