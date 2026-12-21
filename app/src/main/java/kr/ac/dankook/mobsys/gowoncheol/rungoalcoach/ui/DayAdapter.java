package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.R;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.PlannedWorkout;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutResult;
import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.WorkoutType;

/** 이번 주 계획의 요일 목록 (10주차 RecyclerView). */
public class DayAdapter extends RecyclerView.Adapter<DayAdapter.ViewHolder> {

    /** 목록 한 줄에 필요한 값. */
    public static final class DayRow {
        final PlannedWorkout workout;
        final WorkoutResult result;
        final boolean today;

        public DayRow(PlannedWorkout workout, WorkoutResult result, boolean today) {
            this.workout = workout;
            this.result = result;
            this.today = today;
        }
    }

    /** 훈련이 있는 날을 눌렀을 때. */
    public interface OnDayClick {
        void onDayClick(LocalDate date);
    }

    private final List<DayRow> rows = new ArrayList<>();
    private final OnDayClick listener;

    public DayAdapter(OnDayClick listener) {
        this.listener = listener;
    }

    // 화면을 다시 읽을 때마다 목록 전체를 바꾸므로 전체 갱신을 쓴다.
    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<DayRow> newRows) {
        rows.clear();
        rows.addAll(newRows);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_day, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(rows.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        private final View body;
        private final TextView tvDay;
        private final TextView tvName;
        private final TextView tvDetail;
        private final TextView tvAmount;
        private final TextView tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            body = itemView.findViewById(R.id.rowBody);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvName = itemView.findViewById(R.id.tvName);
            tvDetail = itemView.findViewById(R.id.tvDetail);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            Motion.pressable(body);
        }

        void bind(DayRow row, OnDayClick listener) {
            Context c = itemView.getContext();
            PlannedWorkout w = row.workout;
            boolean rest = w.type() == WorkoutType.REST;
            boolean recordable = !rest && w.type() != WorkoutType.RACE;

            tvDay.setText(Labels.dayShort(w.date().getDayOfWeek()));
            tvDay.setTextColor(ContextCompat.getColor(c,
                    row.today ? R.color.accent : rest ? R.color.text_3 : R.color.text_2));
            tvName.setText(Labels.type(c, w.type()));
            tvName.setTextColor(ContextCompat.getColor(c, rest ? R.color.text_3 : R.color.text_1));
            body.setMinimumHeight((int) ((rest ? 32 : 48) * c.getResources().getDisplayMetrics().density));
            if (row.today) {
                body.setBackgroundResource(R.drawable.bg_today);
            } else {
                body.setBackground(null);
            }

            String detail = Labels.rowDetail(c, w);
            tvDetail.setText(detail);
            tvDetail.setVisibility(detail.isEmpty() ? View.GONE : View.VISIBLE);

            String big = Labels.big(c, w);
            tvAmount.setText(big);
            tvAmount.setVisibility(big.isEmpty() ? View.GONE : View.VISIBLE);

            if (recordable) {
                if (row.result == null && row.today) {
                    tvStatus.setText(R.string.status_today);
                    tvStatus.setTextColor(ContextCompat.getColor(c, R.color.accent));
                } else {
                    tvStatus.setText(Labels.status(c, row.result));
                    boolean missed = row.result != null && !row.result.isCompleted();
                    tvStatus.setTextColor(ContextCompat.getColor(c,
                            missed ? R.color.warn : R.color.text_2));
                }
                tvStatus.setVisibility(View.VISIBLE);
                body.setOnClickListener(v -> listener.onDayClick(w.date()));
                body.setClickable(true);
            } else {
                tvStatus.setVisibility(View.GONE);
                body.setOnClickListener(null);
                body.setClickable(false);
            }
        }
    }
}
