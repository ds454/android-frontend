package ds454.locomotive.androidfrontend;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;


import android.view.View;
import android.app.DatePickerDialog;
import android.view.ViewGroup;
import android.widget.ImageButton;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.google.android.material.navigation.NavigationView;
import android.text.Editable;
import android.app.AlertDialog;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import ds454.locomotive.androidfrontend.adapter.JoinedCompetitionAdapter;
import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.generated.grpc.Game;
import ds454.locomotive.generated.grpc.GameAchievement;
import ds454.locomotive.generated.grpc.GameServiceGrpc;
import ds454.locomotive.generated.grpc.GetAchievementsRequest;
import ds454.locomotive.generated.grpc.GetAchievementsResponse;
import ds454.locomotive.generated.grpc.GetCommonGamesRequest;
import ds454.locomotive.generated.grpc.GetGamesResponse;
import ds454.locomotive.generated.grpc.GetThisUserRequest;
import ds454.locomotive.generated.grpc.GetThisUserResponse;
import ds454.locomotive.generated.grpc.GetUserRequest;
import ds454.locomotive.generated.grpc.GetUserResponse;
import ds454.locomotive.generated.grpc.LocomotiveUserInformation;
import ds454.locomotive.generated.grpc.UserServiceGrpc;
import ds454.locomotive.generated.grpc.competition.CompetitionProgressSnapshot;
import ds454.locomotive.generated.grpc.competition.CompetitionServiceGrpc;
import ds454.locomotive.generated.grpc.competition.GetCompetitionProgressRequest;
import ds454.locomotive.generated.grpc.competition.GetCompetitionProgressResponse;
import ds454.locomotive.generated.grpc.competition.GetCompetitionsRequest;
import ds454.locomotive.generated.grpc.competition.GetCompetitionInvitationsRequest;
import ds454.locomotive.generated.grpc.competition.GetCompetitionInvitationsResponse;
import ds454.locomotive.generated.grpc.competition.HandleCompetitionAction;
import ds454.locomotive.generated.grpc.competition.HandleCompetitionInvitationRequest;
import ds454.locomotive.generated.grpc.competition.HandleCompetitionInvitationResponse;
import ds454.locomotive.generated.grpc.competition.MakeCompetitionRequest;
import ds454.locomotive.generated.grpc.competition.MakeCompetitionResponse;
import ds454.locomotive.generated.grpc.competition.ShortCompetition;
import ds454.locomotive.generated.grpc.competition.UserCompetitionProgress;
import ds454.locomotive.generated.grpc.competition.CompetitionAchievement;
import io.grpc.StatusRuntimeException;

public class CompsActivity extends AppCompatActivity implements View.OnClickListener{

    //Image buttons (profile & hamburger menu stuff)
    private ImageButton profileButton;
    private ImageButton hamburgerButton;
    private DrawerLayout drawerLayout;
    private NavigationView dropDownMenu;


    //Comps specific UI and items (user, comps, adapter)
    private RecyclerView compsList;
    private TextView compsEmpty;
    private View invitesBtn, addCompBtn;
    private LocomotiveUserInformation curUser;
    private final List<ShortCompetition> comps = new ArrayList<>();
    private CompetitionAdapter adapter;


    //Exe and grpc stubs
    private final ExecutorService exe = Executors.newSingleThreadExecutor();
    private final CompetitionServiceGrpc.CompetitionServiceBlockingStub compStub = CompetitionServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());
    private final UserServiceGrpc.UserServiceBlockingStub userStub = UserServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());
    private final GameServiceGrpc.GameServiceBlockingStub gameStub = GameServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_comps);

        //Initialize Buttons (and hamburger drawer/drop downs)
        profileButton = findViewById(R.id.profileButton);
        hamburgerButton = findViewById(R.id.hamburgerButton);
        drawerLayout = findViewById(R.id.drawerLayout);
        dropDownMenu = findViewById(R.id.dropDown);

        //On Click Listeners
        profileButton.setOnClickListener(this);
        hamburgerButton.setOnClickListener(this);
        drawerLayout.setOnClickListener(this);
        dropDownMenu.setOnClickListener(this);




        //comps specific UI nad listeners
        compsList = findViewById(R.id.compsList);
        compsEmpty = findViewById(R.id.compsEmpty);
        invitesBtn = findViewById(R.id.invitesButton);
        addCompBtn = findViewById(R.id.addCompButton);

        invitesBtn.setOnClickListener(this);
        addCompBtn.setOnClickListener(this);

        //set up comps adapter and list
        compsList.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CompetitionAdapter();
        compsList.setAdapter(adapter);




        //Drop down menu specific item listener
        dropDownMenu.setNavigationItemSelectedListener(item -> {

            //grab id of item selected
            int picked = item.getItemId();

            if (picked == R.id.dropDownHome){
                startActivity(new Intent(CompsActivity.this, HomeActivity.class));
            }
            else if (picked == R.id.dropDownComps){
                // Already here
                // startActivity(new Intent(CompsActivity.this, CompsActivity.class));
            }
            else if (picked == R.id.dropDownFriends){
                startActivity(new Intent(CompsActivity.this, FriendsActivity.class));
            } else if (picked == R.id.dropDownProfile){
                startActivity(new Intent(CompsActivity.this, ProfileActivity.class));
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
            startActivity(new Intent(CompsActivity.this, ProfileActivity.class));
        }
        else if (id == R.id.hamburgerButton) {
            //open drawer
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START);
            } else {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        } else if (id == R.id.addCompButton) {
            showCreateComp();
        } else if (id == R.id.invitesButton) {
            showInvites();
        }
    }



    //Helper function to load comps
    private void loadComps() {

        exe.execute(()-> {

            //try/catches to stop crashed
            try{
                //get user info
                GetThisUserResponse response = userStub.getThisUser(GetThisUserRequest.getDefaultInstance());

                //check for info
                if(response.hasUserInfo()){
                    //assign user info to curUser
                    curUser = response.getUserInfo();
                }

                //get list of comps
                List<ShortCompetition> loaded = compStub.getCompetitions(GetCompetitionsRequest.getDefaultInstance()).getCompetitionsList();

                runOnUiThread(()->{

                    //clear old comps and add newly loaded ones
                    comps.clear();
                    comps.addAll(loaded);

                    //notify adapter
                    adapter.notifyDataSetChanged();

                    //check is comps empty, if so, show empty comps text
                    compsEmpty.setVisibility(loaded.isEmpty() ? View.VISIBLE:View.GONE);

                });

            } catch (StatusRuntimeException e) {
                runOnUiThread(() -> Toast.makeText(this, "Couldn't load competitions: " + e.getStatus().getCode(), Toast.LENGTH_LONG).show());
            }

        });

    }




    //Helper function adapter for competitions
    private class CompetitionAdapter extends RecyclerView.Adapter<CompetitionAdapter.Holder> {
        @Override public Holder onCreateViewHolder(android.view.ViewGroup parent, int type) {

            //set up card foramat
            LinearLayout card = new LinearLayout(CompsActivity.this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18), dp(16), dp(18), dp(16));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFEFF4FB);
            bg.setCornerRadius(dp(24));
            card.setBackground(bg);
            card.setElevation(dp(4));

            //set up params
            RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(-1, -2);
            params.bottomMargin = dp(14);

            //add params to the card
            card.setLayoutParams(params);

            //set up top header row (comp name and countdown)
            LinearLayout header = new LinearLayout(CompsActivity.this);
            header.setOrientation(LinearLayout.HORIZONTAL);
            //comp name
            TextView name = makeText(22, 0xFF0F2A44);
            name.setTypeface(null, Typeface.BOLD);
            header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            //countdown
            TextView countdown = makeText(13, 0xFFC8102E);
            countdown.setTypeface(null, Typeface.BOLD);
            countdown.setGravity(Gravity.END);
            header.addView(countdown, new LinearLayout.LayoutParams(-2, -2));

            //game setup
            TextView game = makeText(15, 0xFF2B3A4A);

            //rank setup
            TextView rank = makeText(16, 0xFF0F2A44);
            rank.setTypeface(null, Typeface.BOLD);

            //create a progress bar for achievements
            ProgressBar progress = new ProgressBar(CompsActivity.this, null, android.R.attr.progressBarStyleHorizontal);
            progress.setMax(100);
            progress.setProgressDrawable(makeProgressDrawable());
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, dp(18));
            barParams.topMargin = dp(8);

            //add name, game, countdown, progress bar, and rank to the card format
            card.addView(header);
            card.addView(game);
            card.addView(rank);
            card.addView(progress, barParams);

            //retrun the holder of it all
            return new Holder(card, name, game, countdown, progress, rank);
        }

        //bind view holder
        @Override public void onBindViewHolder(Holder h, int position) {

            //get comps position in list
            ShortCompetition c = comps.get(position);

            //set up holder with info grabbed from comp
            h.name.setText(c.getName());
            h.game.setText("Game: " + c.getGameName());
            h.countdown.setText(compCountdown(c));
            h.rank.setText("Loading your rank...");
            h.progress.setProgress(0);

            //set listener to open comp if clicked
            h.itemView.setOnClickListener(v -> openComp(c.getId()));

            exe.execute(() -> {
                try {

                    //get comp stub response
                    GetCompetitionProgressResponse response = compStub.getCompetitionProgress(GetCompetitionProgressRequest.newBuilder().setId(c.getId()).build());

                    //check if response has progress
                    // AE: Updated comp interface so it only returns progress if the competition has started.
                    if (response.hasProgress() && response.getProgress().hasSnapshot()) {

                        //grab out progress
                        CompetitionProgressSnapshot snapshot = response.getProgress().getSnapshot();
                        UserCompetitionProgress mine = snapshot.getYourProgress();

                        //calculate percent complete
                        int percent = Math.round(mine.getProgressPercent() * 100f);

                        runOnUiThread(() -> {

                            //get positioning
                            if (h.getBindingAdapterPosition() != RecyclerView.NO_POSITION && comps.get(h.getBindingAdapterPosition()).getId().equals(c.getId())) {
                                //add progress and rank
                                h.progress.setProgress(percent);
                                //h.rank.setText("Your progress: " + percent + "%     Rank: " + (mine.getRank() > 0 ? "#" + mine.getRank() : "—"));
                                h.rank.setText("Your Rank: " + (mine.getRank() > 0 ? "#" + mine.getRank() : "—")
                                        + "\nYour Achievement Progress: " + percent + "%");
                            }
                        });
                    }
                } catch (Exception ignored) { }
            });
        }

        //get total item count for comp size
        @Override public int getItemCount() {
            return comps.size();
        }

        //holder and all specific involved UIs
        class Holder extends RecyclerView.ViewHolder {
            TextView name, game, countdown, rank;
            ProgressBar progress;

            //quick naming conventions
            Holder(View v, TextView n, TextView g, TextView c, ProgressBar p, TextView r) {
                super(v); name=n; game=g; countdown=c; progress=p; rank=r;
            }
        }
    }





    //Helper function to open comps
    private void openComp(String id) {
        // The detail Activity is a separate implementation; pass the competition ID to it.
        try {
            Intent intent = new Intent(this, Class.forName("ds454.locomotive.androidfrontend.SpecificCompActivity"));
            intent.putExtra("competition_id", id);
            startActivity(intent);
        } catch (ClassNotFoundException e) {
            showToast("Specific competition page has not been created yet.");
        }
    }




    //Helper function to display invites
    private void showInvites() {

        //set up layout for invite contents
        LinearLayout content = verticalLayout();

        //popUp for invites
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Competition Invitations").setView(content).setNegativeButton("Close", null).create();

        exe.execute(() -> {
            try {

                //get response from comp stub
                GetCompetitionInvitationsResponse response = compStub.getCompetitionInvitations(GetCompetitionInvitationsRequest.getDefaultInstance());

                //get invites from comp list
                List<ShortCompetition> invites = response.getCompetitionsList();

                runOnUiThread(() -> {
                    //refresh
                    content.removeAllViews();

                    //text for no invites
                    if (invites.isEmpty()) {
                        //quick add message helper
                        addMessage(content, "You have no pending invitations.");
                    }

                    //for each invite in invites, set up a row
                    for (ShortCompetition invite : invites) {

                        //set up a row
                        LinearLayout row = verticalLayout();
                        row.setPadding(0, 12, 0, 12);

                        //add comp name, host name, and countdown to row
                        addMessage(row, invite.getName());
                        //addMessage(row, "Host: Unavailable"); //TODO: not possible to get host name right now, for future
                        addMessage(row, "Ends: " + formatDate(invite.getEndTime()));

                        //set up btns to accept or reject
                        LinearLayout actions = new LinearLayout(this);
                        actions.setGravity(Gravity.END);
                        Button accept = new Button(this); accept.setText("✓");
                        Button reject = new Button(this); reject.setText("✕");

                        //click listeners to be able to handle invites
                        accept.setOnClickListener(v -> handleInvitation(invite, HandleCompetitionAction.Accept, dialog));
                        reject.setOnClickListener(v -> handleInvitation(invite, HandleCompetitionAction.Decline, dialog));

                        //add accept and reject actions to the row
                        actions.addView(accept);
                        actions.addView(reject);
                        row.addView(actions);

                        //add row to screen fromat
                        content.addView(row);
                    }

                    //check if popUp is displayed, if not, display it
                    if (!dialog.isShowing()) {
                        dialog.show();
                    };
                });
            } catch (Exception e) { showToast("Couldn't load invitations."); }
        });
        dialog.show();
    }




    //Helper function to handle invites
    private void handleInvitation(ShortCompetition invite, HandleCompetitionAction action, AlertDialog dialog) {

        exe.execute(() -> {
            try {

                //get comp stub response
                HandleCompetitionInvitationResponse response = compStub.handleCompetitionInvitation(HandleCompetitionInvitationRequest.newBuilder().setCompetitionId(invite.getId()).setAction(action).build());

                runOnUiThread(() -> {

                    //check if response has an issue
                    if (response.hasProblem()) {
                        showToast(response.getProblem().getMessage());
                    } else {
                        //if not, approve or disaprove invites
                        //TODO: not actually backend possible yet
                        showToast(action == HandleCompetitionAction.Accept ? "Invitation accepted" : "Invitation declined"); dialog.dismiss();
                        //refresh
                        loadComps();
                    }
                });
            } catch (Exception e) { showToast("Couldn't update invitation."); }
        });
    }




    //HUGE Helper Function to display creating a comp
    private void showCreateComp() {

        //huge set up and layout for comp
        LinearLayout layout = verticalLayout();
        layout.setPadding(24, 12, 24, 12);

        //comp name
        EditText nameInput = new EditText(this);
        nameInput.setHint("Competition name");
        layout.addView(nameInput);

        //pick friends text
        TextView step = makeText(14, 0xFF333333);
        step.setText("Choose friends to invite");
        layout.addView(step);

        //search for friends to add
        EditText friendSearch = new EditText(this);
        friendSearch.setHint("Search your friends");
        friendSearch.setEnabled(false);
        layout.addView(friendSearch);

        //friend results to pick from
        LinearLayout friendResults = verticalLayout();

        //scroll through friend results
        android.widget.ScrollView friendScroll = new android.widget.ScrollView(this);
        friendScroll.addView(friendResults); layout.addView(friendScroll, new LinearLayout.LayoutParams(-1, 220));

        //selection for resulting friends
        TextView selectedLabel = makeText(14, 0xFF333333);
        layout.addView(selectedLabel);

        //game selection text next
        TextView gameStep = makeText(14, 0xFF333333);
        gameStep.setText("Select a shared game");
        layout.addView(gameStep);

        //search for shared games
        EditText gameSearch = new EditText(this);
        gameSearch.setHint("Search shared games");
        gameSearch.setEnabled(false);
        layout.addView(gameSearch);

        //game results
        LinearLayout gameResults = verticalLayout();

        //scroll through game results
        android.widget.ScrollView gameScroll = new android.widget.ScrollView(this);
        gameScroll.addView(gameResults);
        layout.addView(gameScroll, new LinearLayout.LayoutParams(-1, 150));

        //pick dates text next
        TextView dates = makeText(14, 0xFF333333);
        dates.setText("Start date: Not selected\nEnd date: Not selected");
        layout.addView(dates);

        //btns for start and end dates
        Button startDate = new Button(this);
        startDate.setText("Choose start date");
        startDate.setEnabled(false);
        layout.addView(startDate);
        Button endDate = new Button(this);
        endDate.setText("Choose end date");
        endDate.setEnabled(false);
        layout.addView(endDate);

        //actual popUp with cancel and create btns
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Create Competition").setView(layout)
            .setNegativeButton("Cancel", null).setPositiveButton("Create", null).create();

        //list of friends, ids, common games
        List<LocomotiveUserInformation> friends = new ArrayList<>();
        Set<String> selectedIds = new HashSet<>();
        List<Game> commonGames = new ArrayList<>();

        //selected game, start time, end time
        Game[] selectedGame = new Game[1];
        long[] start = {0}, end = {0};

        //update for friends picked
        Runnable updateSelected = () -> selectedLabel.setText("Selected friends: " + selectedIds.size());

        //add listener for friend text change
        nameInput.addTextChangedListener(new TextWatcher() {

            @Override public void beforeTextChanged(CharSequence s,int st,int count,int after) {
            }

            //when text changes, clear all previous (as well as hide next steps) and update
            @Override public void onTextChanged(CharSequence s,int st,int before,int count) {
                boolean enabled = s.toString().trim().length() > 0;
                friendSearch.setEnabled(enabled);
                if (!enabled) {
                    selectedIds.clear();
                    friendResults.removeAllViews();
                    commonGames.clear();
                    selectedGame[0] = null;
                    gameSearch.setEnabled(false);
                    gameSearch.setText("");
                    gameResults.removeAllViews();
                    startDate.setEnabled(false);
                    endDate.setEnabled(false);
                    updateSelected.run(); }
            }

            @Override public void afterTextChanged(Editable e) {
            }
        });

        exe.execute(() -> {
            try {

                //get user stub response
                GetThisUserResponse me = userStub.getThisUser(GetThisUserRequest.getDefaultInstance());

                //make sure it has info
                if (me.hasUserInfo()) {

                    //set user info
                    curUser = me.getUserInfo();

                    //for each user id in the users friend list
                    for (String uuid : curUser.getFriendIdsList()) {

                        //get user stub
                        GetUserResponse user = userStub.getUser(GetUserRequest.newBuilder().setUuid(uuid).build());

                        //if it has info, add user to friends
                        if (user.hasUserInfo()) {
                            friends.add(user.getUserInfo());
                        }
                    }
                }

                //render friend choices
                runOnUiThread(() -> renderFriendChoices(friends, "", friendResults, selectedIds, updateSelected,
                        gameSearch, commonGames, gameResults, selectedGame, startDate, endDate));
            } catch (Exception e) { showToast("Couldn't load friends."); }
        });

        //friend search text change listener
        friendSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int st,int count,int after) {
            }
            //when text changes, render everything
            @Override public void onTextChanged(CharSequence s,int st,int before,int count) {
                renderFriendChoices(friends, s.toString(), friendResults, selectedIds, updateSelected,
                        gameSearch, commonGames, gameResults, selectedGame, startDate, endDate);
            }
            @Override public void afterTextChanged(Editable e) {
            }
        });

        //game search text change listener
        gameSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s,int st,int count,int after) {
            }
            //when text changes, render games
            @Override public void onTextChanged(CharSequence s,int st,int before,int count) {
                renderGames(commonGames, s.toString(), gameResults, selectedGame, startDate, endDate);
            }
            @Override public void afterTextChanged(Editable e) {
            }
        });

        //listeners for start and end date to lead to pick date
        startDate.setOnClickListener(v -> pickDate(value -> {
            start[0] = value;
            dates.setText("Start date: " + formatDate(value) + "\nEnd date: " + (end[0] == 0 ? "Not selected" : formatDate(end[0])));
        }));
        endDate.setOnClickListener(v -> pickDate(value -> {
            end[0] = value;
            dates.setText("Start date: " + (start[0] == 0 ? "Not selected" : formatDate(start[0])) + "\nEnd date: " + formatDate(value));
        }));

        //popUp listener for creation of game
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {

            //set comp name
            String compName = nameInput.getText().toString().trim();

            //ensure name isnt empty
            if (compName.isEmpty()) {
                nameInput.setError("Enter a competition name");
                return;
            }
            //encure ids, game, or dates arent empty
            if (selectedIds.isEmpty() || selectedGame[0] == null || start[0] == 0 || end[0] == 0) {
                showToast("Choose at least one friend, a game, and both dates.");
                return;
            }

            //ensure end and start date are in the future and dont flip
            if (end[0] <= start[0] || start[0] < System.currentTimeMillis()/1000L) {
                showToast("Choose valid future dates; the end must be after the start.");
                return;
            }

            //call create comp helper
            createComp(compName, selectedIds, selectedGame[0], start[0], end[0], dialog);
        }));

        dialog.show();
    }






    //Helper to build/format friend choices
    private void renderFriendChoices(List<LocomotiveUserInformation> friends, String input,
                                     LinearLayout target, Set<String> selected, Runnable update,
                                     EditText gameSearch, List<Game> commonGames, LinearLayout gameResults,
                                     Game[] selectedGame, Button startDate, Button endDate) {
        //refresh
        target.removeAllViews();

        //quick set input to lowercase
        String i = input.toLowerCase(Locale.ROOT);

        //for this friend within friends
        for (LocomotiveUserInformation friend : friends) {

            //ensure that input search text is within a friend's username
            if (!friend.getUsername().toLowerCase(Locale.ROOT).contains(i)) continue;

            //fomat a row for the friend, text, params, and check/add btn
            LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL);
            TextView label = makeText(16, 0xFF222222); label.setText(friend.getUsername());
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            Button add = new Button(this);
            add.setText(selected.contains(friend.getUuid()) ? "✓" : "+");

            //set listener for add button
            add.setOnClickListener(v -> {

                //remove or add friend
                if (selected.contains(friend.getUuid())) {
                    selected.remove(friend.getUuid());
                } else {
                    selected.add(friend.getUuid());
                }


                add.setText(selected.contains(friend.getUuid()) ? "✓" : "+");
                update.run();

                if (!selected.isEmpty()) {
                    loadCommonGames(selected, commonGames, gameResults, selectedGame, gameSearch, startDate, endDate);
                }
                else {
                    commonGames.clear(); selectedGame[0] = null; gameSearch.setEnabled(false); gameSearch.setText(""); gameResults.removeAllViews(); startDate.setEnabled(false); endDate.setEnabled(false);
                }
            });
            row.addView(add);
            target.addView(row);
        }
        update.run();
    }





    //Helper to load common games between selected friends
    private void loadCommonGames(Set<String> selected, List<Game> games, LinearLayout results,
                                 Game[] selectedGame, EditText search, Button start, Button end) {

        if (curUser == null) return;

        List<String> ids = new ArrayList<>(selected); ids.add(curUser.getUuid());

        exe.execute(() -> {
            try {

                //get response from game stub
                GetGamesResponse response = gameStub.getCommonGames(GetCommonGamesRequest.newBuilder().addAllUserIds(ids).build());

                //check it has games
                if (response.hasGames()) {
                    //refresh
                    games.clear();

                    //add games
                    games.addAll(response.getGames().getGamesList());

                    //render the games
                    runOnUiThread(() -> {
                        search.setEnabled(true);
                        renderGames(games, search.getText().toString(), results, selectedGame, start, end);
                    });
                } else showToast("Couldn't find games shared by everyone.");
            } catch (Exception e) { showToast("Couldn't load common games."); }
        });
    }





    //Helper to render the games
    private void renderGames(List<Game> games, String input, LinearLayout target, Game[] selected, Button startDate, Button endDate) {
        //refresh
        target.removeAllViews();
        String i = input.toLowerCase(Locale.ROOT);

        //for each game in games
        for (Game game : games) {

            //ensure game had search input in its name
            if (!game.getDisplayName().toLowerCase(Locale.ROOT).contains(i)) continue;

            //pik game btn
            Button choice = new Button(this); choice.setText(game.getDisplayName());

            //pick game listener and set up
            choice.setOnClickListener(v -> {
                selected[0] = game;
                startDate.setEnabled(true);
                endDate.setEnabled(true);
                target.removeAllViews();
                TextView picked = makeText(16, 0xFF222222);
                picked.setText("Selected: " + game.getDisplayName());
                target.addView(picked);
            });
            target.addView(choice);
        }
    }





    //Create comp
    private void createComp(String name, Set<String> friendIds, Game game, long start, long end, AlertDialog dialog) {

        exe.execute(() -> {
            try {

                //get response stub from game stub and build request
                GetAchievementsResponse response = gameStub.getAchievements(GetAchievementsRequest.newBuilder().setAppId(Long.parseLong(game.getAppid())).build());
                MakeCompetitionRequest.Builder request = MakeCompetitionRequest.newBuilder().setName(name).setGameId(game.getAppid()).addAllOtherCompetitors(friendIds).setStartTime(start).setEndTime(end);

                //check for achievemnets
                if (response.hasAchievements()) {

                    //for each achievements in achievements
                    for (GameAchievement achievement : response.getAchievements().getAchievementsList()) {
                        //add win conditions
                        request.addWinConditions(achievement.getName());
                    }
                }

                //get comp response stub
                MakeCompetitionResponse compResponse = compStub.makeCompetition(request.build());

                runOnUiThread(() -> {

                    //check for success, then load comps
                    if (compResponse.hasSuccess()) {
                        dialog.dismiss();
                        showToast("Competition created; invitations sent.");
                        loadComps();
                    } else if (compResponse.hasProblems()) {
                        showToast(compResponse.getProblems().toString());
                    } else {
                        showToast("Couldn't create competition.");
                    }
                });
            } catch (Exception e) { showToast("Couldn't create competition: " + e.getMessage()); }
        });
    }











    //Quick helpers for toast, text, adding a message, vertical layouts,
    //date picked, pick date, comp countdown, format duration, formatDate,
    //dp, progress bar
    private TextView makeText(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0, 5, 0, 5);
        return t;
    }
    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }
    private void addMessage(LinearLayout parent, String message) {
        TextView text = makeText(16, 0xFF222222);
        text.setText(message);
        parent.addView(text);
    }
    private LinearLayout verticalLayout() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(24, 12, 24, 12);
        return l;
    }
    private interface DatePicked {
        void picked(long epochSeconds);
    }
    private void pickDate(DatePicked callback) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (picker, year, month, day) -> {
            Calendar chosen = Calendar.getInstance(); chosen.set(year, month, day, 23, 59, 59);
            callback.picked(chosen.getTimeInMillis()/1000L);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
    private String compCountdown(ShortCompetition c) {
        long now = System.currentTimeMillis()/1000L;
        if (c.getState().getNumber() == 0) return "Starts in: " + formatDuration(Math.max(0, c.getStartTime()-now));
        if (c.getState().getNumber() == 1) return "Ends in: " + formatDuration(Math.max(0, c.getEndTime()-now));
        if (c.getState().getNumber() == 2) return "Finalizing";
        if (c.getState().getNumber() == 3) return "Finished";
        return c.hasCancellationReason() ? "Cancelled: " + c.getCancellationReason() : "Cancelled";
    }
    private String formatDuration(long seconds) {
        long days=seconds/86400, hours=(seconds%86400)/3600, mins=(seconds%3600)/60;
        return days+"d "+hours+"h "+mins+"m";
    }
    private String formatDate(long seconds) {
        return DateFormat.getDateTimeInstance().format(new java.util.Date(seconds*1000L));
    }
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    private Drawable makeProgressDrawable() {
        GradientDrawable track = new GradientDrawable();
        track.setColor(0xFF2D6A12);
        track.setCornerRadius(dp(9));

        GradientDrawable fill = new GradientDrawable();
        fill.setColor(0xFF7ED957);
        fill.setCornerRadius(dp(9));
        ClipDrawable clip = new ClipDrawable(fill, Gravity.START, ClipDrawable.HORIZONTAL);

        LayerDrawable layers = new LayerDrawable(new Drawable[]{track, clip});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        return layers;
    }




    //Override to refresh comps on resume
    @Override
    protected void onResume() {
        super.onResume();
        loadComps();
    }



    //Override for on destroy to clean exe
    @Override protected void onDestroy() {
        super.onDestroy();
        exe.shutdownNow();
    }


}