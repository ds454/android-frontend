package ds454.locomotive.androidfrontend;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import ds454.locomotive.androidfrontend.activities.AuthActivity;
import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.generated.grpc.GetUserRequest;
import ds454.locomotive.generated.grpc.GetUserResponse;
import ds454.locomotive.generated.grpc.UserServiceGrpc;
import ds454.locomotive.generated.grpc.competition.CompetitionAchievement;
import ds454.locomotive.generated.grpc.competition.CompetitionProgressSnapshot;
import ds454.locomotive.generated.grpc.competition.CompetitionServiceGrpc;
import ds454.locomotive.generated.grpc.competition.FullCompetition;
import ds454.locomotive.generated.grpc.competition.GetCompetitionProgressRequest;
import ds454.locomotive.generated.grpc.competition.GetCompetitionProgressResponse;
import ds454.locomotive.generated.grpc.competition.UserCompetitionAchievement;
import ds454.locomotive.generated.grpc.competition.UserCompetitionProgress;
import io.grpc.StatusRuntimeException;

public class SpecificCompActivity extends AppCompatActivity implements View.OnClickListener{

    //Image buttons (profile & hamburger menu stuff)
    private ImageButton profileButton;
    private ImageButton hamburgerButton;
    private DrawerLayout drawerLayout;
    private NavigationView dropDownMenu;



    //Specific comp UI
    private TextView compName;
    private TextView compGame;
    private TextView yourRank;
    private TextView yourProgress;
    private TextView compEnds;
    private ProgressBar yourProgressBar;
    private LinearLayout rankingsList;
    private LinearLayout achievementsList;



    //comp id
    private String compId;



    //Exe and grpc stubs
    private final ExecutorService exe = Executors.newSingleThreadExecutor();
    private final CompetitionServiceGrpc.CompetitionServiceBlockingStub compStub = CompetitionServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());
    private final UserServiceGrpc.UserServiceBlockingStub userStub = UserServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_specific_comp);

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



        //Specific comp UI
        compName = findViewById(R.id.compName);
        compGame = findViewById(R.id.compGame);
        yourRank = findViewById(R.id.yourRank);
        yourProgress = findViewById(R.id.yourProgress);
        yourProgressBar = findViewById(R.id.yourProgressBar);
        compEnds = findViewById(R.id.compEnds);
        rankingsList = findViewById(R.id.rankingsList);
        achievementsList = findViewById(R.id.achievementsList);

        //get comp id from click over
        compId = getIntent().getStringExtra("competition_id");




        //Drop down menu specific item listener
        dropDownMenu.setNavigationItemSelectedListener(item -> {

            //grab id of item selected
            int picked = item.getItemId();

            if (picked == R.id.dropDownHome){
                startActivity(new Intent(SpecificCompActivity.this, HomeActivity.class));
            }
            else if (picked == R.id.dropDownComps){
                startActivity(new Intent(SpecificCompActivity.this, CompsActivity.class));
            }
            else if (picked == R.id.dropDownFriends){
                startActivity(new Intent(SpecificCompActivity.this, FriendsActivity.class));
            } else if (picked == R.id.dropDownProfile){
                startActivity(new Intent(SpecificCompActivity.this, ProfileActivity.class));
            }
            else if (picked == R.id.dropDownAuth) {
                startActivity(new Intent(SpecificCompActivity.this, AuthActivity.class));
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
            startActivity(new Intent(SpecificCompActivity.this, ProfileActivity.class));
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







    //Helper function to load comp
    private void loadComp() {

        //make sure actually got the comp id
        if (compId == null) {
            showToast("No competition was selected.");
            return;
        }

        try {
            exe.execute(() -> {

                //get comp stub response
                GetCompetitionProgressResponse response = compStub.getCompetitionProgress(GetCompetitionProgressRequest.newBuilder().setId(compId).build());

                //check for an issue
                if (response.hasProblem()) {
                    showToast(response.getProblem().getMessage());
                    return;
                }

                //make sure there is a competition with info
                if (!response.hasProgress()) {
                    showToast("Couldn't load competition.");
                    return;
                }

                //grab out the comp
                FullCompetition comp = response.getProgress();

                //text lines for rankings and achievements
                List<String> rankLines = new ArrayList<>();
                List<String> achievementLines = new ArrayList<>();
                int percent = 0;
                String rankText = "—";

                //progress only exists once the comp has started
                if (comp.hasSnapshot()) {

                    CompetitionProgressSnapshot snapshot = comp.getSnapshot();

                    //build each rank row (looks up each user)
                    for (UserCompetitionProgress user : snapshot.getUsersProgressList()) {

                        //get the username from the user stub
                        GetUserResponse userResponse = userStub.getUser(GetUserRequest.newBuilder().setUuid(user.getUserUuid()).build());
                        String username = userResponse.hasUserInfo() ? userResponse.getUserInfo().getUsername() : "Unknown";

                        int userPercent = Math.round(user.getProgressPercent() * 100f);
                        rankLines.add("#" + user.getRank() + ": " + username + " (" + userPercent + "%)");
                    }

                    //users own progress and rank
                    UserCompetitionProgress mine = snapshot.getYourProgress();
                    percent = Math.round(mine.getProgressPercent() * 100f);
                    if (mine.getRank() > 0) {
                        rankText = "#" + mine.getRank();
                    }

                    //find which achievements have been completed
                    Set<String> done = new HashSet<>();
                    for (UserCompetitionAchievement achievement : mine.getAchievementProgressList()) {
                        if (achievement.getCompleted()) {
                            done.add(achievement.getAchievementId());
                        }
                    }

                    //build each achievement row (check if done, x if not)
                    for (CompetitionAchievement achievement : comp.getWinConditionsList()) {
                        achievementLines.add((done.contains(achievement.getAchievementId()) ? "✓ " : "✕ ") + achievement.getAchievementName());
                    }

                } else {
                    //not started yet, still show what the achievements are
                    for (CompetitionAchievement achievement : comp.getWinConditionsList()) {
                        achievementLines.add("✕ " + achievement.getAchievementName());
                    }
                }

                //save as finals so the UI thread can use them
                final int finalPercent = percent;
                final String finalRank = rankText;

                runOnUiThread(() -> {

                    //set the text at the top
                    compName.setText(comp.getName());
                    compGame.setText("Game: " + comp.getGameName());

                    //set your rank, progress, and progress bar
                    yourRank.setText("Your Rank: " + finalRank);
                    yourProgress.setText("Your Progress: " + finalPercent + "%");
                    yourProgressBar.setProgress(finalPercent);

                    //set the countdown at the bottom
                    compEnds.setText(compCountdown(comp));

                    //fill the rankings (or a message if there are none yet)
                    rankingsList.removeAllViews();
                    if (rankLines.isEmpty()) {
                        rankingsList.addView(makeRow("Rankings show up once the competition starts."));
                    }
                    for (String line : rankLines) {
                        rankingsList.addView(makeRow(line));
                    }

                    //fill the achievements
                    achievementsList.removeAllViews();
                    for (String line : achievementLines) {
                        achievementsList.addView(makeRow(line));
                    }
                });
            });

        } catch (StatusRuntimeException e) {
            showToast("Couldn't load competition: " + e.getStatus().getCode());
        }
    }





    //Quick helpers again:
    //toast, make row, dp, countdown, format duration
    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }
    private TextView makeRow(String message) {
        TextView t = new TextView(this);
        t.setText(message);
        t.setTextSize(14);
        t.setTextColor(0xFF01323A);
        t.setPadding(dp(8), dp(6), dp(8), dp(6));
        t.setBackgroundResource(R.drawable.specific_comp_row);
        return t;
    }
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    private String compCountdown(FullCompetition c) {
        long now = System.currentTimeMillis()/1000L;
        if (c.getState().getNumber() == 0) return "Competition Starts In: " + formatDuration(Math.max(0, c.getStartTime()-now));
        if (c.getState().getNumber() == 1) return "Competition Ends In: " + formatDuration(Math.max(0, c.getEndTime()-now));
        if (c.getState().getNumber() == 2) return "Finalizing";
        if (c.getState().getNumber() == 3) return "Finished";
        return c.hasCancellationReason() ? "Cancelled: " + c.getCancellationReason() : "Cancelled";
    }
    private String formatDuration(long seconds) {
        long days=seconds/86400, hours=(seconds%86400)/3600, mins=(seconds%3600)/60;
        return days+" d, "+hours+" h, "+mins+" m";
    }







    //Override to refresh the comp on resume
    @Override
    protected void onResume() {
        super.onResume();
        loadComp();
    }



    //Override for on destroy to clean exe
    @Override
    protected void onDestroy() {
        super.onDestroy();
        exe.shutdownNow();
    }

}