package com.softbankrobotics.pepperapptemplate.Fragments;

import android.content.Context;
import android.os.Bundle;
import androidx.annotation.Nullable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.fragment.app.Fragment;
import com.softbankrobotics.pepperapptemplate.MainActivity;
import com.softbankrobotics.pepperapptemplate.R;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;

import android.media.AudioManager;
import android.media.ToneGenerator;

import java.util.HashMap;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainFragment extends Fragment {

    // UI elements
    private EditText inputTextEditText;
    private Button translateButton;
    private TextView morseCodeOutputTextView;
    private Button resetButton;

    // LED view
    private View morseLedView;

    // Morse timing constants
    private static final int UNIT_DURATION_MS = 150;
    private static final int DOT_DURATION_MS = UNIT_DURATION_MS;
    private static final int DASH_DURATION_MS = 5 * UNIT_DURATION_MS;
    private static final int SYMBOL_GAP_MS = UNIT_DURATION_MS;
    private static final int LETTER_GAP_MS = 5 * UNIT_DURATION_MS;
    private static final int WORD_GAP_MS = 8 * UNIT_DURATION_MS;

    // Audio + executor
    private ToneGenerator toneGenerator;
    private ExecutorService morseExecutor;

    // Morse dictionary
    private final HashMap<Character, String> morseCodeMap = new HashMap<>();

    public MainFragment() {
        morseCodeMap.put('A', ".-");
        morseCodeMap.put('B', "-...");
        morseCodeMap.put('C', "-.-.");
        morseCodeMap.put('D', "-..");
        morseCodeMap.put('E', ".");
        morseCodeMap.put('F', "..-.");
        morseCodeMap.put('G', "--.");
        morseCodeMap.put('H', "....");
        morseCodeMap.put('I', "..");
        morseCodeMap.put('J', ".---");
        morseCodeMap.put('K', "-.-");
        morseCodeMap.put('L', ".-..");
        morseCodeMap.put('M', "--");
        morseCodeMap.put('Ñ', "--.--");
        morseCodeMap.put('N', "-.");
        morseCodeMap.put('O', "---");
        morseCodeMap.put('P', ".--.");
        morseCodeMap.put('Q', "--.-");
        morseCodeMap.put('R', ".-.");
        morseCodeMap.put('S', "...");
        morseCodeMap.put('T', "-");
        morseCodeMap.put('U', "..-");
        morseCodeMap.put('V', "...-");
        morseCodeMap.put('W', ".--");
        morseCodeMap.put('X', "-..-");
        morseCodeMap.put('Y', "-.--");
        morseCodeMap.put('Z', "--..");
        morseCodeMap.put('0', "-----");
        morseCodeMap.put('1', ".----");
        morseCodeMap.put('2', "..---");
        morseCodeMap.put('3', "...--");
        morseCodeMap.put('4', "....-");
        morseCodeMap.put('5', ".....");
        morseCodeMap.put('6', "-....");
        morseCodeMap.put('7', "--...");
        morseCodeMap.put('8', "---..");
        morseCodeMap.put('9', "----.");
        morseCodeMap.put('.', ".-.-.-");
        morseCodeMap.put(',', "--..--");
        morseCodeMap.put('?', "..--..");
        morseCodeMap.put('!', "-.-.--");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_main, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        inputTextEditText = view.findViewById(R.id.input_text_edittext);
        translateButton = view.findViewById(R.id.translate_button);
        morseCodeOutputTextView = view.findViewById(R.id.morse_code_output_textview);
        resetButton = view.findViewById(R.id.main_button_reset);

        // LED reference
        morseLedView = view.findViewById(R.id.morse_led_view);

        // Audio system
        toneGenerator = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
        morseExecutor = Executors.newSingleThreadExecutor();

        translateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                String inputText = inputTextEditText.getText().toString();

                if (inputText.isEmpty()) {
                    morseCodeOutputTextView.setText("Please enter text to translate!");
                    morseCodeOutputTextView.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                    return;
                }

                morseCodeOutputTextView.setTextColor(getResources().getColor(android.R.color.black));

                String morseCode = translateToMorseCode(inputText);
                morseCodeOutputTextView.setText(morseCode);

                playMorseCode(morseCode);
            }
        });

        resetButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                inputTextEditText.setText("");
                morseCodeOutputTextView.setText("");
            }
        });
    }

    // Converts normal text to morse
    private String translateToMorseCode(String text) {
        String upperText = text.toUpperCase(Locale.US);
        StringBuilder morseCodeBuilder = new StringBuilder();

        for (int i = 0; i < upperText.length(); i++) {
            char character = upperText.charAt(i);

            if (morseCodeMap.containsKey(character)) {
                morseCodeBuilder.append(morseCodeMap.get(character));
                morseCodeBuilder.append(" ");
            } else if (character == ' ') {
                morseCodeBuilder.append("/ ");
            }
        }

        return morseCodeBuilder.toString().trim();
    }

    // NEW: set LED color state
    private void setLedColor(final int state) {
        // 0 = off
        // 1 = dot (red)
        // 2 = dash (blue)

        if (getActivity() == null) return;

        getActivity().runOnUiThread(() -> {
            if (morseLedView != null) {
                switch (state) {
                    case 1:
                        morseLedView.setBackgroundResource(R.drawable.morse_led_dot);
                        break;
                    case 2:
                        morseLedView.setBackgroundResource(R.drawable.morse_led_dash);
                        break;
                    default:
                        morseLedView.setBackgroundResource(R.drawable.morse_led_off);
                        break;
                }
            }
        });
    }

    // Play Morse code with synchronized LED color
    private void playMorseCode(final String morseCode) {
        if (toneGenerator == null || morseExecutor == null) return;

        morseExecutor.execute(new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < morseCode.length(); i++) {
                    char c = morseCode.charAt(i);

                    try {
                        switch (c) {

                            case '.':
                                setLedColor(1); // RED
                                toneGenerator.startTone(ToneGenerator.TONE_DTMF_1, DOT_DURATION_MS);
                                Thread.sleep(DOT_DURATION_MS);

                                setLedColor(0);
                                Thread.sleep(SYMBOL_GAP_MS);
                                break;

                            case '-':
                                setLedColor(2); // BLUE
                                toneGenerator.startTone(ToneGenerator.TONE_DTMF_2, DASH_DURATION_MS);
                                Thread.sleep(DASH_DURATION_MS);

                                setLedColor(0);
                                Thread.sleep(SYMBOL_GAP_MS);
                                break;

                            case ' ':
                                setLedColor(0);
                                Thread.sleep(LETTER_GAP_MS - SYMBOL_GAP_MS);
                                break;

                            case '/':
                                setLedColor(0);
                                Thread.sleep(WORD_GAP_MS - SYMBOL_GAP_MS);
                                break;
                        }

                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (toneGenerator != null) {
            toneGenerator.release();
            toneGenerator = null;
        }

        if (morseExecutor != null) {
            morseExecutor.shutdownNow();
            morseExecutor = null;
        }
    }
}
