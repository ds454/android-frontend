package ds454.locomotive.androidfrontend;


import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;


import android.view.View;
import android.widget.ImageButton;
import android.widget.SearchView;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import com.google.android.material.navigation.NavigationView;


public class FriendsActivity extends AppCompatActivity implements View.OnClickListener{

    //Image buttons (profile & hamburger menu stuff)
    private ImageButton profileButton;
    private ImageButton hamburgerButton;
    private DrawerLayout drawerLayout;
    private NavigationView dropDownMenu;


    //Friends Specific UI Things
    private SearchView searchBar;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_friends);

        //Initialize Buttons (and hamburger drawer/drop downs)
        profileButton = findViewById(R.id.profileButton);
        hamburgerButton = findViewById(R.id.hamburgerButton);
        drawerLayout = findViewById(R.id.drawerLayout);
        dropDownMenu = findViewById(R.id.dropDown);


        //Friends Specific UI
        searchBar = findViewById(R.id.searchBar);


        //On Click Listeners
        profileButton.setOnClickListener(this);
        hamburgerButton.setOnClickListener(this);
        drawerLayout.setOnClickListener(this);
        dropDownMenu.setOnClickListener(this);

        //Drop down menu specific item listener
        dropDownMenu.setNavigationItemSelectedListener(item -> {

            //grab id of item selected
            int picked = item.getItemId();

            if (picked == R.id.dropDownHome){
                startActivity(new Intent(FriendsActivity.this, HomeActivity.class));
            }
            else if (picked == R.id.dropDownComps){
                startActivity(new Intent(FriendsActivity.this, CompsActivity.class));
            }
            else if (picked == R.id.dropDownFriends){
                // Already here
                // startActivity(new Intent(FriendsActivity.this, FriendsActivity.class));
            } else if (picked == R.id.dropDownProfile){
                startActivity(new Intent(FriendsActivity.this, ProfileActivity.class));
            }
            else if (picked == R.id.dropDownAuth) {
                startActivity(new Intent(FriendsActivity.this, AuthActivity.class));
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
            startActivity(new Intent(FriendsActivity.this, ProfileActivity.class));
        }
        else if (id == R.id.hamburgerButton) {

            //open drawer
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        }
    }
}