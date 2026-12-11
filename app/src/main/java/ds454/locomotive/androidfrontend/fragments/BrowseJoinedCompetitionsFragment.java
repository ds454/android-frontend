package ds454.locomotive.androidfrontend.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ds454.locomotive.androidfrontend.R;
import ds454.locomotive.androidfrontend.adapter.JoinedCompetitionAdapter;
import ds454.locomotive.androidfrontend.grpc.LocomotiveManagedChannel;
import ds454.locomotive.generated.grpc.competition.CompetitionServiceGrpc;
import ds454.locomotive.generated.grpc.competition.GetCompetitionsRequest;
import ds454.locomotive.generated.grpc.competition.ShortCompetition;
import io.grpc.StatusRuntimeException;

/**
 * Lists the competitions the user has joined.
 * Use the {@link BrowseJoinedCompetitionsFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class BrowseJoinedCompetitionsFragment extends Fragment implements JoinedCompetitionAdapter.JoinedCompetitionOnClickHandler {

    private final CompetitionServiceGrpc.CompetitionServiceBlockingStub stub = CompetitionServiceGrpc.newBlockingStub(LocomotiveManagedChannel.get());

    private final List<ShortCompetition> competitions = new ArrayList<>();
    private JoinedCompetitionAdapter adapter;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public BrowseJoinedCompetitionsFragment() {}

    /**
     * Use this factory method to create a new instance of this fragment.
     *
     * @return A new instance of fragment BrowseJoinedCompetitionsFragment.
     */
    public static BrowseJoinedCompetitionsFragment newInstance() {
        return new BrowseJoinedCompetitionsFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_browse_joined_competitions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rv = view.findViewById(R.id.joined_competitions_scroll);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));

        this.adapter = new JoinedCompetitionAdapter(competitions, this);
        rv.setAdapter(adapter);
    }

    @Override
    public void onStart() {
        super.onStart();
        loadCompetitions();
    }

    @Override
    public void handleClick(String competitionId) {
        // TODO: open the competition's detail screen once it exists
    }

    private void loadCompetitions() {
        executor.execute(() -> {
            List<ShortCompetition> loaded;
            try {
                loaded = getImmutableCompetitions();
            } catch (StatusRuntimeException e) {
                runOnUi(() -> toast("Couldn't load competitions: " + e.getStatus().getCode()));
                return;
            }

            runOnUi(() -> {
                competitions.clear();
                competitions.addAll(loaded);
                adapter.notifyDataSetChanged();
            });
        });
    }

    private List<ShortCompetition> getImmutableCompetitions() {
        var response = stub.getCompetitions(GetCompetitionsRequest.getDefaultInstance());
        return response.getCompetitionsList();
    }

    private void runOnUi(Runnable action) {
        main.post(() -> {
            if (isAdded() && getView() != null) {
                action.run();
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void toast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }
}
