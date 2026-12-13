package ds454.locomotive.androidfrontend;


import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;


import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.generated.grpc.UserServiceGrpc;
import ds454.locomotive.generated.grpc.LocomotiveUserInformation;
import ds454.locomotive.generated.grpc.GetThisUserRequest;
import ds454.locomotive.generated.grpc.GetThisUserResponse;
import ds454.locomotive.generated.grpc.GetUserRequest;
import ds454.locomotive.generated.grpc.GetUserResponse;
import ds454.locomotive.generated.grpc.SearchForUserRequest;
import ds454.locomotive.generated.grpc.SearchForUserResponse;
import ds454.locomotive.generated.grpc.AddFriendRequest;
import ds454.locomotive.generated.grpc.AddFriendResponse;
import ds454.locomotive.generated.grpc.RemoveFriendRequest;
import ds454.locomotive.generated.grpc.RemoveFriendResponse;
import io.grpc.StatusRuntimeException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.protobuf.CodedInputStream;


public class FriendsActivity extends AppCompatActivity implements View.OnClickListener {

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


    //Friends Specific UI Things
    private View searchBar;
    private LinearLayout friendsList;


    //Keeping track of the latest search query
    private String latest = "";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_friends);

        //Get user service
        stub = UserServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());

        //Initialize Buttons (and hamburger drawer/drop downs)
        profileButton = findViewById(R.id.profileButton);
        hamburgerButton = findViewById(R.id.hamburgerButton);
        drawerLayout = findViewById(R.id.drawerLayout);
        dropDownMenu = findViewById(R.id.dropDown);


        //Friends Specific UI
        searchBar = findViewById(R.id.searchBar);
        friendsList = findViewById(R.id.friendsList);

        //Friends Specific load and click listeners
        searchBar.setOnClickListener(this);


        //On Click Listeners
        profileButton.setOnClickListener(this);
        hamburgerButton.setOnClickListener(this);
        drawerLayout.setOnClickListener(this);
        dropDownMenu.setOnClickListener(this);

        //Drop down menu specific item listener
        dropDownMenu.setNavigationItemSelectedListener(item -> {

            //grab id of item selected
            int picked = item.getItemId();

            if (picked == R.id.dropDownHome) {
                startActivity(new Intent(FriendsActivity.this, HomeActivity.class));
            } else if (picked == R.id.dropDownComps) {
                startActivity(new Intent(FriendsActivity.this, CompsActivity.class));
            } else if (picked == R.id.dropDownFriends) {
                // Already here
                // startActivity(new Intent(FriendsActivity.this, FriendsActivity.class));
            } else if (picked == R.id.dropDownProfile) {
                startActivity(new Intent(FriendsActivity.this, ProfileActivity.class));
            } else if (picked == R.id.dropDownAuth) {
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
        if (id == R.id.profileButton) {
            startActivity(new Intent(FriendsActivity.this, ProfileActivity.class));
        } else if (id == R.id.hamburgerButton) {

            //open drawer
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        } else if (id == R.id.searchBar) {
            showSearchPopUp();
        }
    }


    //Helper function to load friends scroll
    private void loadFriends() {

        try {
            exe.execute(() -> {

                //get current user (request and response)
                GetThisUserRequest request = GetThisUserRequest.newBuilder().build();
                GetThisUserResponse response = stub.getThisUser(request);

                //check if info not recieved (error)
                if (!response.hasUserInfo()) {
                    runOnUiThread(() ->
                            Toast.makeText(this, "Could not load user info", Toast.LENGTH_SHORT).show()
                    );
                    //leave
                    return;
                }

                //get current user
                curUser = response.getUserInfo();

                //Temp list of friends info
                List<LocomotiveUserInformation> friends = new ArrayList<>();

                //Grab info for each friend
                for (String friendID : curUser.getFriendIdsList()) {

                    GetUserRequest friendRequest = GetUserRequest.newBuilder().setUuid(friendID).build();
                    GetUserResponse friendsResponse = stub.getUser(friendRequest);

                    //check for info recieved before adding to the list of friends
                    if (friendsResponse.hasUserInfo()) {
                        friends.add(friendsResponse.getUserInfo());
                    }
                }

                //update screen
                runOnUiThread(() -> displayFriends(friends));
            });
        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't load friends: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }


    //Helper function to display friends
    private void displayFriends(List<LocomotiveUserInformation> friends) {

        //clear previous list (for refresh)
        friendsList.removeAllViews();

        //handle empty list (display text)
        if (friends.isEmpty()) {

            //set up no friends text
            TextView emptyFriends = new TextView(this);
            emptyFriends.setText("Add new friends in the search above!");
            emptyFriends.setTextColor(0xFF01323A);
            emptyFriends.setTextSize(20);
            emptyFriends.setTypeface(null, Typeface.BOLD);

            //add text to screen
            friendsList.addView(emptyFriends);
            return;
        }

        //Create a row for each friend
        for (LocomotiveUserInformation friend : friends) {

            //Set up rows
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12, 8, 12, 8);

            //Friend username
            TextView username = new TextView(this);
            username.setText(friend.getUsername());
            username.setTextColor(0xFF01323A);
            username.setTextSize(20);
            username.setTypeface(null, Typeface.BOLD);

            // Give username most of the available space
            LinearLayout.LayoutParams usernameParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);

            //add username and params to row
            row.addView(username, usernameParams);

            // Remove friend button
            Button removeButton = new Button(this);
            removeButton.setText("✕");


            //send to remove friend helper
            removeButton.setOnClickListener(v ->
                    confirmRemove(friend)
            );

            //add the remove button to the row
            row.addView(removeButton);

            //add row to the screen
            friendsList.addView(row);
        }
    }


    //Helper function to confirm removing a friend
    private void confirmRemove(LocomotiveUserInformation friend) {

        //pop up to confirm
        new AlertDialog.Builder(this)
                .setTitle("Remove Friend")
                .setMessage("Are you sure you want to remove " + friend.getUsername() + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (dialog, which) -> {
                    removeFriend(friend);
                })
                .show();

    }


    //Helper function to remove a friend
    private void removeFriend(LocomotiveUserInformation friend) {

        try {
            exe.execute(() -> {

                //build and send request
                RemoveFriendRequest request = RemoveFriendRequest.newBuilder().setFriendUuid(uuidOf(friend)).build();
                RemoveFriendResponse response = stub.removeFriend(request);

                //check for response
                if (response.hasSuccess() && response.getSuccess()) {

                    runOnUiThread(() -> {

                        //alert of removal
                        Toast.makeText(this, "Friend removed", Toast.LENGTH_SHORT).show();

                        //refresh list
                        loadFriends();

                    });
                } else {

                    //if error
                    runOnUiThread(() ->
                            Toast.makeText(this, response.hasProblem() ? response.getProblem().getMessage() : "Could not remove friend", Toast.LENGTH_LONG).show()
                    );
                }
            });
        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't remove friend: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }


    //Helper function to display search for new friends pop up
    private void showSearchPopUp() {

        //popup layout
        LinearLayout format = new LinearLayout(this);
        format.setOrientation(LinearLayout.VERTICAL);
        format.setPadding(30, 20, 30, 20);

        //search input
        EditText searchInput = new EditText(this);
        searchInput.setHint("Search for friends");

        //add edit text to format
        format.addView(searchInput);

        //search friend results
        LinearLayout searchResults = new LinearLayout(this);
        searchResults.setOrientation(LinearLayout.VERTICAL);

        //get results to scroll
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);

        //add results to scroll
        scroll.addView(searchResults);

        //add scroll to format
        format.addView(scroll);

        //build the popUp
        AlertDialog popUp = new AlertDialog
                .Builder(this)
                .setTitle("Find Friends")
                .setView(format)
                .setNegativeButton("Close", null)
                .create();

        //watch for text input edits
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

                //grab input
                String input = s.toString().trim();

                //update latest search
                latest = input;

                //check for empty
                if (input.isEmpty()) {
                    searchResults.removeAllViews();
                } else {
                    //search for users with input
                    searchForUsers(input, searchResults);
                }
            }
        });

        //display popUp
        popUp.show();
    }


    //Helper function to search for users
    private void searchForUsers(String input, LinearLayout searchResults) {

        try {
            exe.execute(() -> {

                //build and send resquest
                SearchForUserRequest request = SearchForUserRequest.newBuilder().setQuery(input).build();
                SearchForUserResponse response = stub.searchForUser(request);

                //check for errors
                if (response.hasProblem()) {

                    runOnUiThread(() -> {

                        if (input.equals(latest)) {

                            //remove views
                            searchResults.removeAllViews();

                            //build error msg
                            TextView error = new TextView(this);
                            error.setText(response.getProblem().getMessage());

                            //display error
                            searchResults.addView(error);
                        }
                    });
                    // return after errors
                    return;
                }

                //get users matching input
                List<LocomotiveUserInformation> matches = response.getQueryResultsList();

                runOnUiThread(() -> {

                    //ignore old results
                    if (!input.equals(latest)) {
                        return;
                    }

                    //refresh views;
                    searchResults.removeAllViews();

                    //track if user is found
                    boolean foundNewUser = false;

                    for (LocomotiveUserInformation user : matches) {

                        //dont display curUser
                        if (curUser != null && uuidOf(user).equals(uuidOf(curUser))) {
                            continue;
                        }

                        //dont display users that are already friends
                        if (curUser != null && curUser.getFriendIdsList().contains(uuidOf(user))) {
                            continue;
                        }

                        //users are found
                        foundNewUser = true;

                        //build a user result row
                        LinearLayout row = new LinearLayout(this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

                        //set up username and params
                        TextView username = new TextView(this);
                        username.setText(user.getUsername());
                        username.setTextSize(16);
                        LinearLayout.LayoutParams usernameParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);

                        //add username and params to row
                        row.addView(username, usernameParams);

                        //add a add friend check mark btn
                        Button addBtn = new Button(this);
                        addBtn.setText("✓");

                        //set on click listener
                        addBtn.setOnClickListener(v -> addFriend(user, input, searchResults));

                        //add the check button to the row
                        row.addView(addBtn);

                        //add row to the screen
                        searchResults.addView(row);
                    }

                    //if no matching users
                    if (!foundNewUser) {
                        TextView empty = new TextView(this);
                        empty.setText("No new users found");
                        empty.setPadding(8, 16, 8, 16);

                        //add no matching users text to screen
                        searchResults.addView(empty);
                    }
                });
            });
        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't search for user: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }


    //Helper to add friend
    private void addFriend(LocomotiveUserInformation user, String input, LinearLayout searchResults) {


        try {
            exe.execute(() -> {

                //build and send request
                AddFriendRequest request = AddFriendRequest.newBuilder().setFriendUuid(uuidOf(user)).build();
                AddFriendResponse response = stub.addFriend(request);

                //check for response
                if (response.hasSuccess() && response.getSuccess()) {

                    runOnUiThread(() -> {

                        //display added text
                        Toast.makeText(this, user.getUsername() + " added!", Toast.LENGTH_SHORT).show();

                        //refresh friends
                        loadFriends();

                        //refresh search results
                        searchForUsers(input, searchResults);

                    });
                } else {
                    //if error, display error msg
                    runOnUiThread(() -> Toast.makeText(this, response.hasProblem() ? response.getProblem().getMessage() : "Could not add friend", Toast.LENGTH_LONG).show());
                }
            });
        } catch (StatusRuntimeException e) {
            runOnUiThread(() -> Toast.makeText(this, "Couldn't add friend: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
        }
    }



    //TODO: Problem, getUuid isnt working, only work around I found that worked:
    //Helper function for uuid
    private static String uuidOf(LocomotiveUserInformation u) {
        try {
            CodedInputStream in = CodedInputStream.newInstance(u.toByteArray());
            int tag;
            while ((tag = in.readTag()) != 0) {
                if ((tag >>> 3) == 1 && (tag & 7) == 2) {
                    return in.readStringRequireUtf8();
                }
                in.skipField(tag);
            }
        } catch (java.io.IOException ignored) { }
        return "";
    }



    //Override on destroy to clean exe
    @Override
    protected void onDestroy() {
        super.onDestroy();
        exe.shutdownNow();
    }


    //Override on resume to refresh friends
    @Override
    protected void onResume() {
        super.onResume();
        loadFriends();
    }

}