package ds454.locomotive.androidfrontend.adapter;

import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ds454.locomotive.androidfrontend.R;
import ds454.locomotive.androidfrontend.util.TimeFormatter;
import ds454.locomotive.generated.grpc.competition.ShortCompetition;

public class JoinedCompetitionAdapter extends RecyclerView.Adapter<JoinedCompetitionAdapter.ViewHolder> {

    private static final long TICK_MS = 1000;

    private final Handler handler = new Handler(Looper.getMainLooper());

    // Rows currently bound to a competition; only these get their status refreshed.
    private final Set<ViewHolder> boundHolders = new HashSet<>();

    // One ticker for the whole adapter, refreshing the status of every bound row.
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            for (var holder : boundHolders) {
                holder.status.setText(buildStatus(holder.comp));
            }
            handler.postDelayed(this, TICK_MS);
        }
    };

    public interface JoinedCompetitionOnClickHandler {
        void handleClick(String competitionId);
    }

    private final List<ShortCompetition> competitions;
    private final JoinedCompetitionOnClickHandler competitionHandler;

    public JoinedCompetitionAdapter(List<ShortCompetition> competitions, JoinedCompetitionOnClickHandler competitionHandler) {
        this.competitions = competitions;
        this.competitionHandler = competitionHandler;
    }

    @NonNull
    @Override
    public JoinedCompetitionAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(
                LayoutInflater
                        .from(parent.getContext())
                        .inflate(R.layout.item_joined_competition,
                                parent,
                                false));
    }

    @Override
    public void onBindViewHolder(@NonNull JoinedCompetitionAdapter.ViewHolder holder, int position) {

        var comp = competitions.get(position);
        holder.comp = comp;

        holder.name.setText(comp.getName());
        holder.status.setText(buildStatus(comp));
        holder.gameName.setText(comp.getGameName());

        holder.openButton.setOnClickListener(view -> competitionHandler.handleClick(comp.getId()));

        boundHolders.add(holder);
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        super.onViewRecycled(holder);
        boundHolders.remove(holder);
        holder.comp = null;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, TICK_MS);
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onDetachedFromRecyclerView(recyclerView);
        handler.removeCallbacks(tick);
        boundHolders.clear();
    }

    public String buildStatus(ShortCompetition comp) {
        var now = System.currentTimeMillis() / 1000L;

        String message;
        switch (comp.getState()) {
            case NOT_STARTED:
                message = "Starting in: " + TimeFormatter.formatTime(Math.max(comp.getStartTime() - now, 0));
                break;

            case RUNNING:
                message = "Ending in: " + TimeFormatter.formatTime(Math.max(comp.getEndTime() - now, 0));
                break;

            case FINALIZING:
                message = "Finalizing...";
                break;

            case FINISHED:
                message = "Finished";
                break;

            case CANCELLED:
                message = comp.hasCancellationReason()
                        ? "Canceled: " + comp.getCancellationReason()
                        : "Canceled";
                break;

            default:
                message = "Getting status...";
        }

        return message;
    }

    @Override
    public int getItemCount() {
        return competitions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        final TextView name;
        final TextView status;
        final TextView gameName;
        final ImageButton openButton;

        // The competition this row is currently showing; null when the row isn't bound.
        ShortCompetition comp;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.joined_competition_name);
            status = itemView.findViewById(R.id.joined_competition_status);
            gameName = itemView.findViewById(R.id.joined_competition_game_name);
            openButton = itemView.findViewById(R.id.joined_competition_open_button);
        }
    }
}
