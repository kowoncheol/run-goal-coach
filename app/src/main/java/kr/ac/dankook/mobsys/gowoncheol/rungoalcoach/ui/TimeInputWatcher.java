package kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import kr.ac.dankook.mobsys.gowoncheol.rungoalcoach.core.TimeText;

/**
 * 시간 입력 칸에서 숫자만 입력해도 콜론을 자동으로 넣는다.
 * 예: 4523 → 45:23, 15500 → 1:55:00
 */
public final class TimeInputWatcher implements TextWatcher {

    private boolean editing;

    public static void attach(EditText... fields) {
        for (EditText field : fields) {
            field.addTextChangedListener(new TimeInputWatcher());
        }
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {
    }

    @Override
    public void afterTextChanged(Editable s) {
        if (editing) {
            return;
        }
        String formatted = TimeText.formatDigits(s.toString());
        if (!formatted.contentEquals(s)) {
            editing = true;
            s.replace(0, s.length(), formatted);
            editing = false;
        }
    }
}
