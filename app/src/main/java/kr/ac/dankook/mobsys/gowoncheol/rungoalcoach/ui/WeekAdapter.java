package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.R;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.data.WeekSummary;

/** 지난 훈련 기록의 주 목록 (10주차 RecyclerView). */
public class WeekAdapter extends RecyclerView.Adapter<WeekAdapter.ViewHolder> {

    /** 한 주를 눌렀을 때. */
    public interface OnWeekClick {
        void onWeekClick(LocalDate weekStart);
    }

    private final List<WeekSummary> weeks = new ArrayList<>();
    private final OnWeekClick listener;

    public WeekAdapter(OnWeekClick listener) {
        this.listener = listener;
    }

    // 화면을 다시 읽을 때마다 목록 전체를 바꾸므로 전체 갱신을 쓴다.
    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<WeekSummary> newWeeks) {
        weeks.clear();
        weeks.addAll(newWeeks);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_week, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(weeks.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return weeks.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final View body;
        private final TextView tvWeek;
        private final TextView tvRange;
        private final TextView tvVerdict;
        private final TextView tvRuns;
        private final TextView tvKm;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            body = itemView.findViewById(R.id.rowBody);
            tvWeek = itemView.findViewById(R.id.tvWeek);
            tvRange = itemView.findViewById(R.id.tvRange);
            tvVerdict = itemView.findViewById(R.id.tvVerdict);
            tvRuns = itemView.findViewById(R.id.tvRuns);
            tvKm = itemView.findViewById(R.id.tvKm);
            Motion.pressable(body);
        }

        void bind(WeekSummary w, OnWeekClick listener) {
            Context c = itemView.getContext();
            String week = w.weekNo > 0 ? c.getString(R.string.history_week, w.weekNo) + " · "
                    + Labels.phase(c, w.phase) : Labels.phase(c, w.phase);
            tvWeek.setText(week);
            tvRange.setText(Labels.weekRange(c, w.weekStart));
            tvVerdict.setText(w.basis != null ? Labels.head(c, w.basis)
                    : c.getString(R.string.history_pending));
            tvRuns.setText(c.getString(R.string.history_runs, w.completed, w.planned));
            tvKm.setText(c.getString(R.string.history_km, Labels.km(w.doneKm), Labels.km(w.plannedKm)));
            body.setOnClickListener(v -> listener.onWeekClick(w.weekStart));
        }
    }
}
