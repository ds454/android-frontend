package ds454.locomotive.androidfrontend;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;


import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import com.google.android.material.navigation.NavigationView;


public class ProfileActivity extends AppCompatActivity implements View.OnClickListener{

    //Image buttons (profile & hamburger menu stuff)
    private ImageButton profileButton;
    private ImageButton hamburgerButton;
    private DrawerLayout drawerLayout;
    private NavigationView dropDownMenu;

    //Profile Text and Edit button
    private TextView usernameText;
    private TextView steamIDText;
    private Button editButton;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        //Initialize Buttons (and hamburger drawer/drop downs)
        profileButton = findViewById(R.id.profileButton);
        hamburgerButton = findViewById(R.id.hamburgerButton);
        drawerLayout = findViewById(R.id.drawerLayout);
        dropDownMenu = findViewById(R.id.dropDown);

        //Intialize Profile Specific text and button
        usernameText = findViewById(R.id.UsernameText);
        steamIDText = findViewById(R.id.SteamIDText);
        editButton = findViewById(R.id.EditButton);


        //TODO: grab and set text with Username and ID
        //usernameText.setText(HERE)
        //steamIDText.setText(HERE)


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

            //TODO: ACTIVATE POP UP

        }
    }
}