//Please don't replace listeners with lambda!

package uk.lgl.modmenu;

import android.animation.ValueAnimator;
import android.annotation.TargetApi;
import android.app.ActivityManager;
import android.app.ActivityManager.RunningAppProcessInfo;
import android.app.AlertDialog;
import android.app.Service;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.text.Html;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.Base64;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebView;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RelativeLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import com.topjohnwu.superuser.Shell;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.widget.RelativeLayout.ALIGN_PARENT_LEFT;
import static android.widget.RelativeLayout.ALIGN_PARENT_RIGHT;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.widget.HorizontalScrollView;
import android.graphics.PixelFormat;
import android.content.Context;
import java.util.ArrayList;
import java.io.File;
import java.util.Iterator;
import java.util.Locale;
import com.topjohnwu.superuser.internal.Utils;

public class FloatingModMenuService extends Service {
    //********** Here you can easly change the menu appearance **********//

    //***************** TARGET *********//
    String LibName = "libLibServer.so";
    String targetPackage = "com.netmarble.sololv";


    //region Variable
    public static final String TAG = "Mod_Menu"; //Tag for logcat
    // ---------- ImGui style palette ----------
    int TEXT_COLOR = Color.parseColor("#FFFFFF");
    int TEXT_COLOR_2 = Color.parseColor("#FFFFFF");
    int BTN_COLOR = Color.parseColor("#2A4D80");        // button
    int BTN_PRESSED = Color.parseColor("#3D6FB8");      // button pressed
    int TAB_COLOR = Color.parseColor("#2A4D80");
    int TAB_ACTIVE = Color.parseColor("#3074C4");
    int TITLE_BG = Color.parseColor("#2A4D80");
    int FRAME_BG = Color.parseColor("#1F365A");         // checkbox / slider background
    int ACCENT = Color.parseColor("#3B8CF0");           // slider fill / check mark
    int WINDOW_BORDER = Color.parseColor("#3A4358");
    int MENU_BG_COLOR = Color.parseColor("#F0121417");  //#AARRGGBB
    int MENU_FEATURE_BG_COLOR = Color.TRANSPARENT;
    int MENU_WIDTH = 340;
    int MENU_HEIGHT = 200;
    float MENU_CORNER = 0f;                             // ImGui = square corners
    int ICON_SIZE = 45; //Change both width and height of image
    float ICON_ALPHA = 0.7f; //Transparent
    int ToggleON = Color.parseColor("#3B8CF0");
    int ToggleOFF = Color.parseColor("#1F365A");
    int BtnON = Color.parseColor("#2E7D4F");
    int BtnOFF = Color.parseColor("#7A2B2B");
    int CategoryBG = Color.parseColor("#2A4D80");
    int SeekBarColor = Color.parseColor("#3B8CF0");
    int SeekBarProgressColor = Color.parseColor("#3B8CF0");
    int CheckBoxColor = Color.parseColor("#3B8CF0");
    int RadioColor = Color.parseColor("#FFFFFF");
    String NumberTxtColor = "#8CC4FF";
    HorizontalScrollView tabScroll;
    LinearLayout tabBar;
    //********************************************************************//
    RelativeLayout mCollapsed, mRootContainer;
    LinearLayout mExpanded, patches, mSettings, mCollapse;
    LinearLayout.LayoutParams scrlLLExpanded, scrlLL;
    private WindowManager.LayoutParams espParams;
    private NepEsp overlayView;
    WindowManager mWindowManager;
    WindowManager.LayoutParams params;
    ImageView startimage;
    FrameLayout rootFrame;
    ScrollView scrollView;

    boolean stopChecking;
    private volatile String lastInjectError = "";

    //initialize methods from the native library
    native void setTitleText(TextView textView);

    native void setHeadingText(TextView textView);

    native String Icon();

    native String IconWebViewData();

    native String[] getFeatureList();

    native String[] settingsList();

    native boolean isGameLibLoaded();

    static native void DrawOn(NepEsp espView, Canvas canvas);

    native boolean IsConnected();

    native void Init();

    native void Stop();
    //endregion

    // Flip this on once DrawOn()/DrawESP() in the native lib actually draws something.
    // Until then the ESP overlay is a full-screen window with a 60fps thread drawing
    // nothing every frame -- pure overhead, and one more window for the system to manage.
    private static final boolean ENABLE_ESP_OVERLAY = false;

    //When this Class is called the code in this function will be executed
    @Override
    public void onCreate() {
        super.onCreate();
        Preferences.context = this;
        //Create the menu
        initFloating();
        if (ENABLE_ESP_OVERLAY) {
            this.overlayView = new NepEsp((Context) this);
            DrawCanvas();
        }
    }

    private int getLayoutType() {
        int LAYOUT_FLAG;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_PHONE;
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_TOAST;
        } else {
            LAYOUT_FLAG = WindowManager.LayoutParams.TYPE_SYSTEM_ALERT;
        }
        return LAYOUT_FLAG;
    }
    private void DrawCanvas() {


        WindowManager.LayoutParams layoutParams;
        this.espParams = layoutParams = new WindowManager.LayoutParams(
			WindowManager.LayoutParams.MATCH_PARENT,
			WindowManager.LayoutParams.MATCH_PARENT,
			this.getLayoutType(),
			WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
			WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
			PixelFormat.TRANSLUCENT);
        layoutParams.gravity = Gravity.TOP | Gravity.START;
        this.espParams.x = 0;
        this.espParams.y = 100;
        this.mWindowManager.addView((View) this.overlayView, (ViewGroup.LayoutParams) this.espParams);
    }


    //Here we write the code for our Menu
    // Reference: https://www.androidhive.info/2016/11/android-floating-widget-like-facebook-chat-head/
    private void initFloating() {
        rootFrame = new FrameLayout(this); // Global markup
        rootFrame.setOnTouchListener(onTouchListener());
        mRootContainer = new RelativeLayout(this); // Markup on which two markups of the icon and the menu itself will be placed
        mCollapsed = new RelativeLayout(this); // Markup of the icon (when the menu is minimized)
        mCollapsed.setVisibility(View.VISIBLE);
        mCollapsed.setAlpha(ICON_ALPHA);

        //********** The box of the mod menu **********
        mExpanded = new LinearLayout(this); // Menu markup (when the menu is expanded)
        mExpanded.setVisibility(View.GONE);
        mExpanded.setBackgroundColor(MENU_BG_COLOR);
        mExpanded.setOrientation(LinearLayout.VERTICAL);
        // mExpanded.setPadding(1, 1, 1, 1); //So borders would be visible
        mExpanded.setLayoutParams(new LinearLayout.LayoutParams(dp(MENU_WIDTH), WRAP_CONTENT));
        GradientDrawable gdMenuBody = new GradientDrawable();
        gdMenuBody.setCornerRadius(MENU_CORNER); //Set corner
        gdMenuBody.setColor(MENU_BG_COLOR); //Set background color
        gdMenuBody.setStroke(dp(1), WINDOW_BORDER); //Set border
        mExpanded.setBackground(gdMenuBody); //Apply GradientDrawable to it

        //********** The icon to open mod menu **********
        startimage = new ImageView(this);
        startimage.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension = (int) TypedValue.applyDimension(1, ICON_SIZE, getResources().getDisplayMetrics()); //Icon size
        startimage.getLayoutParams().height = applyDimension;
        startimage.getLayoutParams().width = applyDimension;
        //startimage.requestLayout();
        startimage.setScaleType(ImageView.ScaleType.FIT_XY);
        byte[] decode = Base64.decode(Icon(), 0);
        startimage.setImageBitmap(BitmapFactory.decodeByteArray(decode, 0, decode.length));
        ((ViewGroup.MarginLayoutParams) startimage.getLayoutParams()).topMargin = convertDipToPixels(10);
        //Initialize event handlers for buttons, etc.
        startimage.setOnTouchListener(onTouchListener());
        startimage.setOnClickListener(new View.OnClickListener() {
				public void onClick(View view) {
					mCollapsed.setVisibility(View.GONE);
					mExpanded.setVisibility(View.VISIBLE);
				}
			});

        //********** The icon in Webview to open mod menu **********
        WebView wView = new WebView(this); //Icon size width=\"50\" height=\"50\"
        wView.setLayoutParams(new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT));
        int applyDimension2 = (int) TypedValue.applyDimension(1, ICON_SIZE, getResources().getDisplayMetrics()); //Icon size
        wView.getLayoutParams().height = applyDimension2;
        wView.getLayoutParams().width = applyDimension2;
        wView.loadData("<html>" +
					   "<head></head>" +
					   "<body style=\"margin: 0; padding: 0\">" +
					   "<img src=\"" + IconWebViewData() + "\" width=\"" + ICON_SIZE + "\" height=\"" + ICON_SIZE + "\" >" +
					   "</body>" +
					   "</html>", "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setAlpha(ICON_ALPHA);
		//  wView.getSettings().setAppCacheEnabled(true);
        wView.setOnTouchListener(onTouchListener());

        //********** Settings icon **********
        TextView settings = new TextView(this); //Android 5 can't show ⚙, instead show other icon instead
        settings.setText(Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M ? "⚙" : "\uD83D\uDD27");
        settings.setTextColor(TEXT_COLOR);
        settings.setTypeface(Typeface.DEFAULT_BOLD);
        settings.setTextSize(20.0f);
        RelativeLayout.LayoutParams rlsettings = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlsettings.addRule(ALIGN_PARENT_LEFT);
        settings.setLayoutParams(rlsettings);
        settings.setOnClickListener(new View.OnClickListener() {
				boolean settingsOpen;

				@Override
				public void onClick(View v) {
					try {
						settingsOpen = !settingsOpen;
						if (settingsOpen) {
							scrollView.removeView(patches);
							scrollView.addView(mSettings);
							scrollView.scrollTo(0, 0);
						} else {
							scrollView.removeView(mSettings);
							scrollView.addView(patches);
						}
					} catch (IllegalStateException e) {
					}
				}
			});

        //********** Settings **********
        mSettings = new LinearLayout(this);
        mSettings.setOrientation(LinearLayout.VERTICAL);
        featureList(settingsList(), mSettings);

        //********** Title text **********
        RelativeLayout titleText = new RelativeLayout(this);
        titleText.setBackgroundColor(TITLE_BG);
        titleText.setPadding(dp(8), dp(6), dp(8), dp(6));
        titleText.setOnTouchListener(onTouchListener()); //drag the menu by its title bar
        titleText.setVerticalGravity(16);

        TextView title = new TextView(this);
        title.setTextColor(TEXT_COLOR);
        title.setTextSize(16.0f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        RelativeLayout.LayoutParams rl = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rl.addRule(RelativeLayout.CENTER_HORIZONTAL);
        title.setLayoutParams(rl);
        setTitleText(title);

        //********** Heading text **********
        TextView heading = new TextView(this);
        //heading.setText(Html.fromHtml(Heading()));
        heading.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        heading.setMarqueeRepeatLimit(-1);
        heading.setSingleLine(true);
        heading.setSelected(true);
        heading.setTextColor(TEXT_COLOR);
        heading.setTextSize(10.0f);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(0, 0, 0, 5);
        heading.setVisibility(View.GONE); //ImGui window has no marquee
        setHeadingText(heading);

        //********** Mod menu feature list **********
        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(dp(6), dp(6), dp(6), dp(2));
        tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.setVisibility(View.GONE); //shown after injection
        tabScroll.addView(tabBar);

        scrollView = new ScrollView(this);
        //Auto size. To set size manually, change the width and height example 500, 500
        scrlLL = new LinearLayout.LayoutParams(MATCH_PARENT, dp(MENU_HEIGHT));
        scrlLLExpanded = new LinearLayout.LayoutParams(mExpanded.getLayoutParams());
        scrlLLExpanded.weight = 1.0f;
        scrollView.setLayoutParams(Preferences.isExpanded ? scrlLLExpanded : scrlLL);
        scrollView.setBackgroundColor(MENU_FEATURE_BG_COLOR);
        patches = new LinearLayout(this);
        patches.setOrientation(LinearLayout.VERTICAL);
        patches.setPadding(dp(8), dp(4), dp(8), dp(8));

        //********** RelativeLayout for buttons **********
        RelativeLayout relativeLayout = new RelativeLayout(this);
        relativeLayout.setPadding(10, 3, 10, 3);
        relativeLayout.setVerticalGravity(Gravity.CENTER);

        //**********  Hide/Kill button **********
        RelativeLayout.LayoutParams lParamsHideBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsHideBtn.addRule(ALIGN_PARENT_LEFT);

        Button hideBtn = new Button(this);
        hideBtn.setLayoutParams(lParamsHideBtn);
        hideBtn.setBackgroundColor(Color.TRANSPARENT);
        hideBtn.setText("HIDE/KILL (Hold)");
        hideBtn.setTextColor(TEXT_COLOR);
        hideBtn.setOnClickListener(new View.OnClickListener() {
				public void onClick(View view) {
					mCollapsed.setVisibility(View.VISIBLE);
					mCollapsed.setAlpha(0);
					mExpanded.setVisibility(View.GONE);
					Toast.makeText(view.getContext(), "Icon hidden. Remember the hidden icon position", Toast.LENGTH_LONG).show();
				}
			});
        hideBtn.setOnLongClickListener(new View.OnLongClickListener() {
				public boolean onLongClick(View view) {
					Toast.makeText(view.getContext(), "Menu service killed", Toast.LENGTH_LONG).show();
					FloatingModMenuService.this.stopSelf();
					return false;
				}
			});

        //********** Close button **********
        RelativeLayout.LayoutParams lParamsCloseBtn = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        lParamsCloseBtn.addRule(ALIGN_PARENT_RIGHT);

        Button closeBtn = new Button(this);
        closeBtn.setLayoutParams(lParamsCloseBtn);
        closeBtn.setBackgroundColor(Color.TRANSPARENT);
        closeBtn.setText("MINIMIZE");
        closeBtn.setTextColor(TEXT_COLOR);
        closeBtn.setOnClickListener(new View.OnClickListener() {
				public void onClick(View view) {
					mCollapsed.setVisibility(View.VISIBLE);
					mCollapsed.setAlpha(ICON_ALPHA);
					mExpanded.setVisibility(View.GONE);
				}
			});

        //********** Params **********
        //Variable to check later if the phone supports Draw over other apps permission
        int iparams = Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O ? 2038 : 2002;
        params = new WindowManager.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, iparams, 8, -3);
        params.gravity = 51;
        params.x = 0;
        params.y = 100;

        //********** ImGui style X button (tap = minimize, hold = kill) **********
        TextView xBtn = new TextView(this);
        xBtn.setText("\u2715");
        xBtn.setTextColor(TEXT_COLOR_2);
        xBtn.setTextSize(18.0f);
        xBtn.setPadding(dp(8), 0, dp(4), 0);
        RelativeLayout.LayoutParams rlX = new RelativeLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
        rlX.addRule(ALIGN_PARENT_RIGHT);
        xBtn.setLayoutParams(rlX);
        xBtn.setOnClickListener(new View.OnClickListener() {
				public void onClick(View view) {
					mCollapsed.setVisibility(View.VISIBLE);
					mCollapsed.setAlpha(ICON_ALPHA);
					mExpanded.setVisibility(View.GONE);
				}
			});
        xBtn.setOnLongClickListener(new View.OnLongClickListener() {
				public boolean onLongClick(View view) {
					Toast.makeText(view.getContext(), "Menu service killed", Toast.LENGTH_LONG).show();
					FloatingModMenuService.this.stopSelf();
					return true;
				}
			});

        //********** Adding view components **********
        rootFrame.addView(mRootContainer);
        mRootContainer.addView(mCollapsed);
        mRootContainer.addView(mExpanded);
        if (IconWebViewData() != null) {
            mCollapsed.addView(wView);
        } else {
            mCollapsed.addView(startimage);
        }
        titleText.addView(title);
        titleText.addView(settings);
        titleText.addView(xBtn);
        mExpanded.addView(titleText);
        mExpanded.addView(heading);
        mExpanded.addView(tabScroll);
        scrollView.addView(patches);
        mExpanded.addView(scrollView);
        relativeLayout.addView(hideBtn);
        relativeLayout.addView(closeBtn);
        //mExpanded.addView(relativeLayout); //bottom bar replaced by the X button in the title bar
        mExpanded.addView(createResizeGrip());
        mWindowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        mWindowManager.addView(rootFrame, params);

        final Handler handler = new Handler();
        handler.postDelayed(new Runnable() {
				boolean viewLoaded = false;

				@Override
				public void run() {
					//If the save preferences is enabled, it will check if game lib is loaded before starting menu
					//Comment the if-else code out except startService if you want to run the app and test preferences
					if (Preferences.loadPref && !isGameLibLoaded() && !stopChecking) {
						if (!viewLoaded) {
							patches.addView(Category("Save preferences was been enabled. Waiting for game lib to be loaded...\n\nForce load menu may not apply mods instantly. You would need to reactivate them again"));
							patches.addView(Button(-100, "Force load menu"));
							viewLoaded = true;
						}
						handler.postDelayed(this, 600);
					} else {
						patches.removeAllViews();
						InjectBtn(patches);
						//  buildTabs(getFeatureList());
					}
				}
			}, 500);
    }

    // ---------- ImGui style helpers ----------
    private GradientDrawable flat(int color) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(color);
        return gd;
    }

    private void styleButton(Button b) {
        StateListDrawable sl = new StateListDrawable();
        sl.addState(new int[]{android.R.attr.state_pressed}, flat(BTN_PRESSED));
        sl.addState(new int[]{}, flat(BTN_COLOR));
        b.setBackground(sl);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(34));
        b.setPadding(dp(10), dp(4), dp(10), dp(4));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            b.setStateListAnimator(null); //no material shadow
    }

    //Square checkbox with a tick, like ImGui::Checkbox
    private class CheckDrawable extends Drawable {
        private final boolean checked;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        CheckDrawable(boolean checked) {
            this.checked = checked;
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            p.setStyle(Paint.Style.FILL);
            p.setColor(FRAME_BG);
            c.drawRect(b, p);
            if (checked) {
                float w = b.width(), h = b.height();
                Path path = new Path();
                path.moveTo(b.left + w * 0.22f, b.top + h * 0.52f);
                path.lineTo(b.left + w * 0.42f, b.top + h * 0.74f);
                path.lineTo(b.left + w * 0.78f, b.top + h * 0.28f);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(w * 0.13f);
                p.setStrokeCap(Paint.Cap.SQUARE);
                p.setColor(ACCENT);
                c.drawPath(path, p);
            }
        }

        @Override
        public int getIntrinsicWidth() {
            return dp(24);
        }

        @Override
        public int getIntrinsicHeight() {
            return dp(24);
        }

        @Override
        public void setAlpha(int alpha) {
            p.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter cf) {
            p.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    //Splits the feature list on "Category_" entries and shows each one as a tab
    private void buildTabs(String[] all) {
        final List<String> names = new ArrayList<>();
        final List<List<String>> groups = new ArrayList<>();
        List<String> cur = null;
        for (String f : all) {
            if (f.startsWith("Category_")) {
                names.add(f.substring("Category_".length()));
                cur = new ArrayList<>();
                groups.add(cur);
            } else {
                if (cur == null) {
                    names.add("Main");
                    cur = new ArrayList<>();
                    groups.add(cur);
                }
                cur.add(f);
            }
        }
        if (groups.isEmpty()) {
            featureList(all, patches);
            return;
        }

        final LinearLayout[] pages = new LinearLayout[groups.size()];
        final Button[] tabs = new Button[groups.size()];
        tabBar.removeAllViews();

        for (int i = 0; i < groups.size(); i++) {
            final int idx = i;
            Button t = new Button(this);
            t.setAllCaps(false);
            t.setText(names.get(i));
            t.setTextColor(TEXT_COLOR_2);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setTextSize(13.0f);
            t.setMinHeight(0);
            t.setMinimumHeight(0);
            t.setMinWidth(0);
            t.setMinimumWidth(0);
            t.setPadding(dp(12), dp(6), dp(12), dp(6));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
                t.setStateListAnimator(null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
            lp.setMargins(0, 0, dp(4), 0);
            t.setLayoutParams(lp);
            t.setOnClickListener(new View.OnClickListener() {
					public void onClick(View v) {
						if (pages[idx] == null) {
							pages[idx] = new LinearLayout(FloatingModMenuService.this);
							pages[idx].setOrientation(LinearLayout.VERTICAL);
							featureList(groups.get(idx).toArray(new String[0]), pages[idx]);
						}
						patches.removeAllViews();
						patches.addView(pages[idx]);
						scrollView.scrollTo(0, 0);
						for (int k = 0; k < tabs.length; k++)
							tabs[k].setBackground(flat(k == idx ? TAB_ACTIVE : TAB_COLOR));
					}
				});
            tabs[i] = t;
            tabBar.addView(t);
        }
        tabScroll.setVisibility(View.VISIBLE);
        tabs[0].performClick();
    }

    //ImGui style resize grip (bottom right corner). Drag to resize the menu
    private View createResizeGrip() {
        final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final boolean[] active = {false};
        View grip = new View(this) {
            @Override
            protected void onDraw(Canvas c) {
                gp.setStyle(Paint.Style.FILL);
                gp.setColor(active[0] ? ACCENT : TAB_ACTIVE);
                Path t = new Path();
                t.moveTo(getWidth(), 0);
                t.lineTo(getWidth(), getHeight());
                t.lineTo(0, getHeight());
                t.close();
                c.drawPath(t, gp);
            }
        };
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(18), dp(18));
        lp.gravity = Gravity.RIGHT;
        grip.setLayoutParams(lp);
        grip.setOnTouchListener(new View.OnTouchListener() {
				float startX, startY;
				int startW, startH, chrome;

				@Override
				public boolean onTouch(View v, MotionEvent e) {
					switch (e.getAction()) {
						case MotionEvent.ACTION_DOWN:
							startX = e.getRawX();
							startY = e.getRawY();
							startW = mExpanded.getWidth();
							startH = scrollView.getHeight();
							chrome = mExpanded.getHeight() - startH; //title + tabs + grip
							active[0] = true;
							v.invalidate();
							return true;
						case MotionEvent.ACTION_MOVE:
							int maxW = getResources().getDisplayMetrics().widthPixels;
							int maxH = getResources().getDisplayMetrics().heightPixels;
							int w = Math.max(dp(220), Math.min(maxW, startW + (int) (e.getRawX() - startX)));
							int h = Math.max(dp(100), startH + (int) (e.getRawY() - startY));
							//Bottom of the window must stay on screen. If there is no room left,
							//slide the window up instead of refusing to grow downwards.
							int room = maxH - params.y - chrome;
							if (h > room) {
								int newY = Math.max(0, params.y - (h - room));
								if (newY != params.y) {
									params.y = newY;
									mWindowManager.updateViewLayout(rootFrame, params);
								}
								h = Math.min(h, maxH - params.y - chrome);
							}
							ViewGroup.LayoutParams ep = mExpanded.getLayoutParams();
							ep.width = w;
							mExpanded.setLayoutParams(ep);
							if (!Preferences.isExpanded) {
								scrlLL.height = h;
								scrollView.setLayoutParams(scrlLL);
							}
							return true;
						case MotionEvent.ACTION_UP:
						case MotionEvent.ACTION_CANCEL:
							active[0] = false;
							v.invalidate();
							return true;
					}
					return false;
				}
			});
        return grip;
    }

    private View.OnTouchListener onTouchListener() {
        return new View.OnTouchListener() {
            final View collapsedView = mCollapsed;
            final View expandedView = mExpanded;
            private float initialTouchX, initialTouchY;
            private int initialX, initialY;

            public boolean onTouch(View view, MotionEvent motionEvent) {
                switch (motionEvent.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = motionEvent.getRawX();
                        initialTouchY = motionEvent.getRawY();
                        return true;
                    case MotionEvent.ACTION_UP:
                        int rawX = (int) (motionEvent.getRawX() - initialTouchX);
                        int rawY = (int) (motionEvent.getRawY() - initialTouchY);
                        mExpanded.setAlpha(1f);
                        mCollapsed.setAlpha(1f);
                        //The check for Xdiff <10 && YDiff< 10 because sometime elements moves a little while clicking.
                        //So that is click event.
                        if (rawX < 10 && rawY < 10 && isViewCollapsed()) {
                            //When user clicks on the image view of the collapsed layout,
                            //visibility of the collapsed layout will be changed to "View.GONE"
                            //and expanded view will become visible.
                            try {
                                collapsedView.setVisibility(View.GONE);
                                expandedView.setVisibility(View.VISIBLE);
                            } catch (NullPointerException e) {

                            }
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        mExpanded.setAlpha(0.5f);
                        mCollapsed.setAlpha(0.5f);
                        //Calculate the X and Y coordinates of the view.
                        params.x = initialX + ((int) (motionEvent.getRawX() - initialTouchX));
                        params.y = initialY + ((int) (motionEvent.getRawY() - initialTouchY));
                        //Update the layout with new X & Y coordinate
                        mWindowManager.updateViewLayout(rootFrame, params);
                        return true;
                    default:
                        return false;
                }
            }
        };
    }

    private void featureList(String[] listFT, LinearLayout linearLayout) {
        //Currently looks messy right now. Let me know if you have improvements
        linearLayout.removeAllViews();
        int featNum, subFeat = 0;
        LinearLayout llBak = linearLayout;

        for (int i = 0; i < listFT.length; i++) {
            boolean switchedOn = false;
            //Log.i("featureList", listFT[i]);
            String feature = listFT[i];
            if (feature.contains("True_")) {
                switchedOn = true;
                feature = feature.replaceFirst("True_", "");
            }

            linearLayout = llBak;
            if (feature.contains("CollapseAdd_")) {
                //if (collapse != null)
                linearLayout = mCollapse;
                feature = feature.replaceFirst("CollapseAdd_", "");
            }
            String[] str = feature.split("_");

            //Assign feature number
            if (TextUtils.isDigitsOnly(str[0]) || str[0].matches("-[0-9]*")) {
                featNum = Integer.parseInt(str[0]);
                feature = feature.replaceFirst(str[0] + "_", "");
                subFeat++;
            } else {
                //Subtract feature number. We don't want to count ButtonLink, Category, RichTextView and RichWebView
                featNum = i - subFeat;
            }
            String[] strSplit = feature.split("_");
            switch (strSplit[0]) {
                case "Toggle":
                    linearLayout.addView(Switch(featNum, strSplit[1], switchedOn));
                    break;
                case "SeekBar":
                    linearLayout.addView(SeekBar(featNum, strSplit[1], Integer.parseInt(strSplit[2]), Integer.parseInt(strSplit[3])));
                    break;
                case "Button":
                    linearLayout.addView(Button(featNum, strSplit[1]));
                    break;
                case "ButtonOnOff":
                    linearLayout.addView(ButtonOnOff(featNum, strSplit[1], switchedOn));
                    break;
                case "Spinner":
                    linearLayout.addView(Spinner(featNum, strSplit[1], strSplit[2]));
                    break;
                case "InputText":
                    linearLayout.addView(TextField(featNum, strSplit[1], false, 0));
                    break;
                case "InputValue":
                    if (strSplit.length == 3)
                        linearLayout.addView(TextField(featNum, strSplit[2], true, Integer.parseInt(strSplit[1])));
                    if (strSplit.length == 2)
                        linearLayout.addView(TextField(featNum, strSplit[1], true, 0));
                    break;
                case "CheckBox":
                    linearLayout.addView(CheckBox(featNum, strSplit[1], switchedOn));
                    break;
                case "RadioButton":
                    linearLayout.addView(RadioButton(featNum, strSplit[1], strSplit[2]));
                    break;
                case "Collapse":
                    Collapse(linearLayout, strSplit[1]);
                    subFeat++;
                    break;
                case "ButtonLink":
                    subFeat++;
                    linearLayout.addView(ButtonLink(strSplit[1], strSplit[2]));
                    break;
                case "Category":
                    subFeat++;
                    linearLayout.addView(Category(strSplit[1]));
                    break;
                case "RichTextView":
                    subFeat++;
                    linearLayout.addView(RichTextView(strSplit[1]));
                    break;
                case "RichWebView":
                    subFeat++;
                    linearLayout.addView(RichWebView(strSplit[1]));
                    break;
            }
        }
    }

    private View Switch(final int featNum, final String featName, boolean swiOn) {
        final Switch switchR = new Switch(this);
        ColorStateList buttonStates = new ColorStateList(
			new int[][]{
				new int[]{-android.R.attr.state_enabled},
				new int[]{android.R.attr.state_checked},
				new int[]{}
			},
			new int[]{
				Color.BLUE,
				ToggleON, // ON
				ToggleOFF // OFF
			}
        );
        //Set colors of the switch. Comment out if you don't like it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            switchR.getThumbDrawable().setTintList(buttonStates);
            switchR.getTrackDrawable().setTintList(buttonStates);
        }
        switchR.setText(featName);
        switchR.setTextColor(TEXT_COLOR_2);
        switchR.setPadding(10, 5, 0, 5);
        switchR.setChecked(Preferences.loadPrefBool(featName, featNum, swiOn));
        switchR.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				public void onCheckedChanged(CompoundButton compoundButton, boolean bool) {
					Preferences.changeFeatureBool(featName, featNum, bool);
					switch (featNum) {
						case -1: //Save perferences
							Preferences.with(switchR.getContext()).writeBoolean(-1, bool);
							if (bool == false)
								Preferences.with(switchR.getContext()).clear(); //Clear perferences if switched off
							break;
						case -3:
							Preferences.isExpanded = bool;
							scrollView.setLayoutParams(bool ? scrlLLExpanded : scrlLL);
							break;
					}
				}
			});
        return switchR;
    }

    private View SeekBar(final int featNum, final String featName, final int min, int max) {
        int loadedProg = Preferences.loadPrefInt(featName, featNum);
        final int startVal = (loadedProg == 0) ? min : loadedProg;

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(3), 0, dp(3));

        FrameLayout frame = new FrameLayout(this);
        frame.setLayoutParams(new LinearLayout.LayoutParams(0, dp(26), 1f));

        SeekBar seekBar = new SeekBar(this);
        seekBar.setPadding(dp(5), 0, dp(5), 0);
        seekBar.setLayoutParams(new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        frame.setBackgroundColor(FRAME_BG);
        LayerDrawable track = new LayerDrawable(new Drawable[]{
													flat(Color.TRANSPARENT),
													new ClipDrawable(flat(Color.TRANSPARENT), Gravity.LEFT, ClipDrawable.HORIZONTAL)});
        track.setId(0, android.R.id.background);
        track.setId(1, android.R.id.progress);
        seekBar.setProgressDrawable(track);
        GradientDrawable noThumb = new GradientDrawable();
        noThumb.setColor(ACCENT); //ImGui slider grab
        noThumb.setSize(dp(10), dp(26));
        seekBar.setThumb(noThumb);
		seekBar.setMax(max);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            seekBar.setMin(min); //setMin for Oreo and above
        seekBar.setProgress(startVal);

        final TextView valueText = new TextView(this);
        valueText.setText(String.valueOf(startVal));
        valueText.setTextColor(TEXT_COLOR_2);
        valueText.setTypeface(Typeface.DEFAULT_BOLD);
        valueText.setTextSize(14.0f);
        valueText.setGravity(Gravity.CENTER);
        valueText.setLayoutParams(new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
				public void onStartTrackingTouch(SeekBar seekBar) {
				}

				public void onStopTrackingTouch(SeekBar seekBar) {
				}

				public void onProgressChanged(SeekBar seekBar, int i, boolean z) {
					//if progress is greater than minimum, don't go below. Else, set progress
					seekBar.setProgress(i < min ? min : i);
					Preferences.changeFeatureInt(featName, featNum, i < min ? min : i);
					valueText.setText(String.valueOf(i < min ? min : i));
				}
			});

        TextView label = new TextView(this);
        label.setText(featName);
        label.setTextColor(TEXT_COLOR_2);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextSize(14.0f);
        label.setPadding(dp(8), 0, 0, 0);

        frame.addView(seekBar);
        frame.addView(valueText);
        row.addView(frame);
        row.addView(label);
        return row;
    }

    private View Button(final int featNum, final String featName) {
        final Button button = new Button(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams.setMargins(0, dp(3), 0, dp(3));
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setAllCaps(false); //Disable caps to support html
        button.setText(Html.fromHtml(featName));
        styleButton(button);
        button.setOnClickListener(new View.OnClickListener() {
				public void onClick(View v) {
					switch (featNum) {
						case -4:
							Logcat.Save(getApplicationContext());
							break;
						case -5:
							Logcat.Clear(getApplicationContext());
							break;
						case -6:
							scrollView.removeView(mSettings);
							scrollView.addView(patches);
							break;
						case -100:
							stopChecking = true;
							break;
					}
					Preferences.changeFeatureInt(featName, featNum, 0);
				}
			});

        return button;
    }

    private View ButtonLink(final String featName, final String url) {
        final Button button = new Button(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams.setMargins(0, dp(3), 0, dp(3));
        button.setLayoutParams(layoutParams);
        button.setAllCaps(false); //Disable caps to support html
        button.setTextColor(TEXT_COLOR_2);
        button.setText(Html.fromHtml(featName));
        styleButton(button);
        button.setOnClickListener(new View.OnClickListener() {
				public void onClick(View v) {
					Intent intent = new Intent(Intent.ACTION_VIEW);
					intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
					intent.setData(Uri.parse(url));
					startActivity(intent);
				}
			});
        return button;
    }

    private View ButtonOnOff(final int featNum, String featName, boolean switchedOn) {
        final Button button = new Button(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams.setMargins(0, dp(3), 0, dp(3));
        button.setLayoutParams(layoutParams);
        button.setTextColor(TEXT_COLOR_2);
        button.setAllCaps(false); //Disable caps to support html

        final String finalfeatName = featName.replace("OnOff_", "");
        boolean isOn = Preferences.loadPrefBool(featName, featNum, switchedOn);
        if (isOn) {
            button.setText(Html.fromHtml(finalfeatName + ": ON"));
            button.setBackgroundColor(BtnON);
            isOn = false;
        } else {
            button.setText(Html.fromHtml(finalfeatName + ": OFF"));
            button.setBackgroundColor(BtnOFF);
            isOn = true;
        }
        final boolean finalIsOn = isOn;
        button.setOnClickListener(new View.OnClickListener() {
				boolean isOn = finalIsOn;

				public void onClick(View v) {
					Preferences.changeFeatureBool(finalfeatName, featNum, isOn);
					//Log.d(TAG, finalfeatName + " " + featNum + " " + isActive2);
					if (isOn) {
						button.setText(Html.fromHtml(finalfeatName + ": ON"));
						button.setBackgroundColor(BtnON);
						isOn = false;
					} else {
						button.setText(Html.fromHtml(finalfeatName + ": OFF"));
						button.setBackgroundColor(BtnOFF);
						isOn = true;
					}
				}
			});
        return button;
    }

    private View Spinner(final int featNum, final String featName, final String list) {
        Log.d(TAG, "spinner " + featNum + " " + featName + " " + list);
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackgroundColor(FRAME_BG);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));

        final Spinner spinner = new Spinner(this, Spinner.MODE_DROPDOWN);
        spinner.setBackground(null); //our own arrow box is used instead
        spinner.setLayoutParams(new LinearLayout.LayoutParams(0, MATCH_PARENT, 1f));
        spinner.setPopupBackgroundDrawable(flat(Color.parseColor("#1B2230")));

        TextView arrow = new TextView(this);
        arrow.setText("\u25BC");
        arrow.setTextColor(TEXT_COLOR_2);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackgroundColor(BTN_COLOR);
        arrow.setLayoutParams(new LinearLayout.LayoutParams(dp(34), MATCH_PARENT));
        arrow.setOnClickListener(new View.OnClickListener() {
				public void onClick(View v) {
					spinner.performClick();
				}
			});
        //Creating the ArrayAdapter instance having the list
        ArrayAdapter aa = new ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, lists) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getView(position, convertView, parent);
                t.setTextColor(TEXT_COLOR_2);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                return t;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView t = (TextView) super.getDropDownView(position, convertView, parent);
                t.setTextColor(TEXT_COLOR_2);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                t.setBackgroundColor(Color.parseColor("#1B2230"));
                return t;
            }
        };
        aa.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        //Setting the ArrayAdapter data on the Spinner'
        spinner.setAdapter(aa);
        spinner.setSelection(Preferences.loadPrefInt(featName, featNum));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
				@Override
				public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
					Preferences.changeFeatureInt(spinner.getSelectedItem().toString(), featNum, position);
					((TextView) parentView.getChildAt(0)).setTextColor(TEXT_COLOR_2);
				}

				@Override
				public void onNothingSelected(AdapterView<?> parent) {
				}
			});
        box.addView(spinner);
        box.addView(arrow);

        TextView label = new TextView(this);
        label.setText(featName);
        label.setTextColor(TEXT_COLOR_2);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        label.setTextSize(14.0f);
        label.setPadding(dp(8), 0, 0, 0);

        row.addView(box);
        row.addView(label);
        return row;
    }

    private View TextField(final int featNum, final String featName, final boolean numOnly, final int maxValue) {
        final EditTextString edittextstring = new EditTextString();
        final EditTextNum edittextnum = new EditTextNum();
        LinearLayout linearLayout = new LinearLayout(this);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        layoutParams.setMargins(0, dp(3), 0, dp(3));

        final Button button = new Button(this);
        if (numOnly) {
            int num = Preferences.loadPrefInt(featName, featNum);
            edittextnum.setNum((num == 0) ? 1 : num);
            button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + ((num == 0) ? 1 : num) + "</font>"));
        } else {
            String string = Preferences.loadPrefString(featName, featNum);
            edittextstring.setString((string == "") ? "" : string);
            button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + string + "</font>"));
        }
        button.setAllCaps(false);
        button.setLayoutParams(layoutParams);
        styleButton(button);
        button.setTextColor(TEXT_COLOR_2);
        button.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View view) {
					final AlertDialog alert = new AlertDialog.Builder(getApplicationContext(), 2).create();
					if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
						Objects.requireNonNull(alert.getWindow()).setType(Build.VERSION.SDK_INT >= 26 ? 2038 : 2002);
					}
					alert.setOnCancelListener(new DialogInterface.OnCancelListener() {
							public void onCancel(DialogInterface dialog) {
								InputMethodManager imm = (InputMethodManager) getSystemService(getApplicationContext().INPUT_METHOD_SERVICE);
								imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
							}
						});

					//LinearLayout
					LinearLayout linearLayout1 = new LinearLayout(getApplicationContext());
					linearLayout1.setPadding(5, 5, 5, 5);
					linearLayout1.setOrientation(LinearLayout.VERTICAL);
					linearLayout1.setBackgroundColor(MENU_FEATURE_BG_COLOR);

					//TextView
					final TextView TextViewNote = new TextView(getApplicationContext());
					TextViewNote.setText("Tap OK to apply changes. Tap outside to cancel");
					if (maxValue != 0)
						TextViewNote.setText("Tap OK to apply changes. Tap outside to cancel\nMax value: " + maxValue);
					TextViewNote.setTextColor(TEXT_COLOR_2);

					//Edit text
					final EditText edittext = new EditText(getApplicationContext());
					edittext.setMaxLines(1);
					edittext.setWidth(convertDipToPixels(300));
					edittext.setTextColor(TEXT_COLOR_2);
					if (numOnly) {
						edittext.setInputType(InputType.TYPE_CLASS_NUMBER);
						edittext.setKeyListener(DigitsKeyListener.getInstance("0123456789-"));
						InputFilter[] FilterArray = new InputFilter[1];
						FilterArray[0] = new InputFilter.LengthFilter(10);
						edittext.setFilters(FilterArray);
					} else {
						edittext.setText(edittextstring.getString());
					}
					edittext.setOnFocusChangeListener(new View.OnFocusChangeListener() {
							@Override
							public void onFocusChange(View v, boolean hasFocus) {
								InputMethodManager imm = (InputMethodManager) getSystemService(getApplicationContext().INPUT_METHOD_SERVICE);
								if (hasFocus) {
									imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, InputMethodManager.HIDE_IMPLICIT_ONLY);
								} else {
									imm.toggleSoftInput(InputMethodManager.HIDE_IMPLICIT_ONLY, 0);
								}
							}
						});
					edittext.requestFocus();

					//Button
					Button btndialog = new Button(getApplicationContext());
					styleButton(btndialog);
					btndialog.setTextColor(TEXT_COLOR_2);
					btndialog.setText("OK");
					btndialog.setOnClickListener(new View.OnClickListener() {
							@Override
							public void onClick(View view) {
								if (numOnly) {
									int num;
									try {
										num = Integer.parseInt(TextUtils.isEmpty(edittext.getText().toString()) ? "0" : edittext.getText().toString());
										if (maxValue != 0 &&  num >= maxValue)
											num = maxValue;
									} catch (NumberFormatException ex) {
										num = 2147483640;
									}
									edittextnum.setNum(num);
									button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + num + "</font>"));
									alert.dismiss();
									Preferences.changeFeatureInt(featName, featNum, num);
								} else {
									String str = edittext.getText().toString();
									edittextstring.setString(edittext.getText().toString());
									button.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + str + "</font>"));
									alert.dismiss();
									Preferences.changeFeatureString(featName, featNum, str);
								}
								edittext.setFocusable(false);
							}
						});

					linearLayout1.addView(TextViewNote);
					linearLayout1.addView(edittext);
					linearLayout1.addView(btndialog);
					alert.setView(linearLayout1);
					alert.show();
				}
			});

        linearLayout.addView(button);
        return linearLayout;
    }

    private View CheckBox(final int featNum, final String featName, boolean switchedOn) {
        final CheckBox checkBox = new CheckBox(this);
        checkBox.setText(featName);
        checkBox.setTextColor(TEXT_COLOR_2);
        checkBox.setTypeface(Typeface.DEFAULT_BOLD);
        checkBox.setTextSize(14.0f);
        StateListDrawable checkStates = new StateListDrawable();
        checkStates.addState(new int[]{android.R.attr.state_checked}, new CheckDrawable(true));
        checkStates.addState(new int[]{}, new CheckDrawable(false));
        checkBox.setButtonDrawable(checkStates);
        checkBox.setPadding(dp(8), dp(4), 0, dp(4));
        checkBox.setChecked(Preferences.loadPrefBool(featName, featNum, switchedOn));
        checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (checkBox.isChecked()) {
						Preferences.changeFeatureBool(featName, featNum, isChecked);
					} else {
						Preferences.changeFeatureBool(featName, featNum, isChecked);
					}
				}
			});
        return checkBox;
    }

    private View RadioButton(final int featNum, String featName, final String list) {
        //Credit: LoraZalora
        final List<String> lists = new LinkedList<>(Arrays.asList(list.split(",")));

        final TextView textView = new TextView(this);
        textView.setText(featName + ":");
        textView.setTextColor(TEXT_COLOR_2);

        final RadioGroup radioGroup = new RadioGroup(this);
        radioGroup.setPadding(10, 5, 10, 5);
        radioGroup.setOrientation(LinearLayout.VERTICAL);
        radioGroup.addView(textView);

        for (int i = 0; i < lists.size(); i++) {
            final RadioButton Radioo = new RadioButton(this);
            final String finalfeatName = featName, radioName = lists.get(i);
            View.OnClickListener first_radio_listener = new View.OnClickListener() {
                public void onClick(View v) {
                    textView.setText(Html.fromHtml(finalfeatName + ": <font color='" + NumberTxtColor + "'>" + radioName));
                    Preferences.changeFeatureInt(finalfeatName, featNum, radioGroup.indexOfChild(Radioo));
                }
            };
            System.out.println(lists.get(i));
            Radioo.setText(lists.get(i));
            Radioo.setTextColor(Color.LTGRAY);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
                Radioo.setButtonTintList(ColorStateList.valueOf(RadioColor));
            Radioo.setOnClickListener(first_radio_listener);
            radioGroup.addView(Radioo);
        }

        int index = Preferences.loadPrefInt(featName, featNum);
        if (index > 0) { //Preventing it to get an index less than 1. below 1 = null = crash
            textView.setText(Html.fromHtml(featName + ": <font color='" + NumberTxtColor + "'>" + lists.get(index - 1)));
            ((RadioButton) radioGroup.getChildAt(index)).setChecked(true);
        }

        return radioGroup;
    }

    private void Collapse(LinearLayout linLayout, final String text) {
        LinearLayout.LayoutParams layoutParamsLL = new LinearLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT);
        layoutParamsLL.setMargins(0, 5, 0, 0);

        LinearLayout collapse = new LinearLayout(this);
        collapse.setLayoutParams(layoutParamsLL);
        collapse.setVerticalGravity(16);
        collapse.setOrientation(LinearLayout.VERTICAL);

        final LinearLayout collapseSub = new LinearLayout(this);
        collapseSub.setVerticalGravity(16);
        collapseSub.setPadding(dp(4), 0, 0, dp(2));
        collapseSub.setOrientation(LinearLayout.VERTICAL);
        collapseSub.setBackgroundColor(Color.TRANSPARENT);
        collapseSub.setVisibility(View.GONE);
        mCollapse = collapseSub;

        final TextView textView = new TextView(this);
        textView.setBackgroundColor(Color.TRANSPARENT);
        textView.setText("\u25B6  " + text);
        textView.setGravity(Gravity.CENTER_VERTICAL);
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTextSize(15.0f);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(dp(6), dp(8), 0, dp(8));
        textView.setOnClickListener(new View.OnClickListener() {
				boolean isChecked;

				@Override
				public void onClick(View v) {

					boolean z = !this.isChecked;
					this.isChecked = z;
					if (z) {
						collapseSub.setVisibility(View.VISIBLE);
						textView.setText("\u25BC  " + text);
						return;
					}
					collapseSub.setVisibility(View.GONE);
					textView.setText("\u25B6  " + text);
				}
			});
        collapse.addView(textView);
        collapse.addView(collapseSub);
        linLayout.addView(collapse);
    }

    private View Category(String text) {
        TextView textView = new TextView(this);
        textView.setBackgroundColor(CategoryBG);
        textView.setText(Html.fromHtml(text));
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(TEXT_COLOR_2);
        textView.setTypeface(null, Typeface.BOLD);
        textView.setPadding(0, 5, 0, 5);
        return textView;
    }

    private View RichTextView(String text) {
        TextView textView = new TextView(this);
        textView.setText(Html.fromHtml(text));
        textView.setTextColor(TEXT_COLOR_2);
        textView.setPadding(10, 5, 10, 5);
        return textView;
    }

    private View RichWebView(String text) {
        WebView wView = new WebView(this);
        wView.loadData(text, "text/html", "utf-8");
        wView.setBackgroundColor(0x00000000); //Transparent
        wView.setPadding(0, 5, 0, 5);
		// wView.getSettings().setAppCacheEnabled(false);
        return wView;
    }

    // --- MODIFIED INJECT BTN ---
    private void InjectBtn(LinearLayout l) {
		l.removeAllViews();

		// 1. Instructions Text (Updated)
		TextView textView = new TextView(this);
		textView.setBackgroundColor(Color.parseColor("#00000000"));
		textView.setText("Click Start to inject the menu into the game.\nEnsure the game is running in the background.");
		textView.setGravity(Gravity.CENTER_HORIZONTAL);
		textView.setTextSize(14.0f);
		textView.setTextColor(Color.YELLOW);
		textView.setTypeface(null, Typeface.BOLD);
		textView.setPadding(10, 5, 10, 5);

		// 2. Status Text
		final TextView statusText = new TextView(this);
		statusText.setText("Status: Checking for game...");
		statusText.setTextColor(Color.YELLOW);
		statusText.setGravity(Gravity.CENTER_HORIZONTAL);
		statusText.setPadding(10, 10, 10, 10);
		statusText.setTextSize(13.0f);

		// 3. Button
		LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
		layoutParams.setMargins(0, dp(3), 0, dp(3));

		// Renamed to Start
		final Button startBtn = new Button(this);
		startBtn.setLayoutParams(layoutParams);
		startBtn.setTextColor(TEXT_COLOR_2);
		startBtn.setAllCaps(false);
		startBtn.setText(Html.fromHtml("<b>Start</b>"));
		styleButton(startBtn);

		// 4. Auto-Check PID Loop
		final Handler pidHandler = new Handler(Looper.getMainLooper());
		final Runnable[] checkPidRunnable = new Runnable[1];

		checkPidRunnable[0] = new Runnable() {
			@Override
			public void run() {
				// If button is disabled, injection is in progress, don't overwrite text
				if (!startBtn.isEnabled()) {
					pidHandler.postDelayed(checkPidRunnable[0], 3000);
					return;
				}

				new Thread(new Runnable() {
						@Override
						public void run() {
							final int pid = getProcessID(targetPackage);
							new Handler(Looper.getMainLooper()).post(new Runnable() {
									@Override
									public void run() {
										if (!startBtn.isEnabled()) return; 

										if (pid > 0) {
											statusText.setTextColor(Color.GREEN);
											statusText.setText("Status: Game detected! PID (" + pid + "). Ready to inject.");
										} else {
											statusText.setTextColor(Color.RED);
											statusText.setText("Status: Game not found. Please open the game.");
										}
										pidHandler.postDelayed(checkPidRunnable[0], 3000); // Check every 3 seconds
									}
								});
						}
					}).start();
			}
		};
		pidHandler.post(checkPidRunnable[0]);

		// 5. Root Injection Logic
		startBtn.setOnClickListener(new View.OnClickListener() {
				@Override
				public void onClick(View view) {
					startBtn.setEnabled(false);
					startBtn.setText("Injecting...");
					statusText.setTextColor(Color.YELLOW);
					statusText.setText("Status: Verifying PID and Injecting...");

					new Thread(new Runnable() {
							@Override
							public void run() {
								final int pid = getProcessID(targetPackage);

								new Handler(Looper.getMainLooper()).post(new Runnable() {
										@Override
										public void run() {
											if (pid <= 0) {
												statusText.setTextColor(Color.RED);
												statusText.setText("Status: PID NOT FOUND! Open game first.");
												startBtn.setEnabled(true);
												startBtn.setText(Html.fromHtml("<b>Start</b>"));
											} else {
												statusText.setTextColor(Color.GREEN);
												statusText.setText("Status: Found PID (" + pid + "). Injecting...");

												new Thread(new Runnable() {
														@Override
														public void run() {
															final boolean success = InjectRoot(LibName, pid);

															new Handler(Looper.getMainLooper()).post(new Runnable() {
																	@Override
																	public void run() {
																		if (success && IsConnected()) {
																			statusText.setTextColor(Color.GREEN);
																			statusText.setText("Status: Injection Successful!");
																			pidHandler.removeCallbacks(checkPidRunnable[0]); // Stop checking
																			buildTabs(getFeatureList());
																			Toast.makeText(FloatingModMenuService.this, "Injection Success!", Toast.LENGTH_LONG).show();

																			// Hide the Start button since we are now injected
																			startBtn.setVisibility(View.GONE);

																		} else {
																			statusText.setTextColor(Color.RED);
																			String reason = (lastInjectError == null || lastInjectError.isEmpty())
																				? "Injection Failed." : "Injection Failed: " + lastInjectError;
																			statusText.setText("Status: " + reason);
																			// Stop the old PID loop, its views are about to be removed
																			pidHandler.removeCallbacks(checkPidRunnable[0]);
																			// Reset the native side so Retry starts from a clean socket instead
																			// of racing whatever the previous failed attempt left behind.
																			try { Stop(); } catch (Throwable ignored) {}

																			String[] NotInjected = {"Category_Not Injected"};
																			featureList(NotInjected, patches); // clears patches, then adds the category

																			// Retry button below "Not Injected"
																			Button retryBtn = new Button(FloatingModMenuService.this);
																			LinearLayout.LayoutParams retryLp = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
																			retryLp.setMargins(0, dp(3), 0, dp(3));
																			retryBtn.setLayoutParams(retryLp);
																			retryBtn.setTextColor(TEXT_COLOR_2);
																			retryBtn.setAllCaps(false);
																			retryBtn.setText(Html.fromHtml("<b>Retry</b>"));
																			styleButton(retryBtn);
																			retryBtn.setOnClickListener(new View.OnClickListener() {
																					@Override
																					public void onClick(View v) {
																						InjectBtn(patches); // rebuilds the Start screen with a fresh PID check loop
																					}
																				});
																			patches.addView(retryBtn);

																			Toast.makeText(FloatingModMenuService.this, "Injection Failed!", Toast.LENGTH_LONG).show();
																		}
																	}
																});
														}
													}).start();
											}
										}
									});
							}
						}).start();
				}
			});

		// Add everything to the layout
		l.addView(textView);
		l.addView(statusText);
		l.addView(startBtn); // Only adding the single Start button now
	}

    // --- MODIFIED GET PROCESS ID ---
    public static int getProcessID(String pkg) {
        int pid = -1;
        if (Shell.rootAccess()) {
            List<String> outs = new ArrayList<>();
            // "pidof" is a native Android command and is much more reliable
            Shell.su("pidof " + pkg).to(outs).exec();
            if (outs.size() > 0 && !outs.get(0).trim().isEmpty()) {
                try {
                    // pidof might return multiple PIDs, take the first one
                    String[] pids = outs.get(0).trim().split(" ");
                    pid = Integer.parseInt(pids[0]);
                } catch (NumberFormatException ignored) {}
            }
        } else {
            Shell.Result out = Shell.sh("/system/bin/ps -A | grep \"" + pkg + "\"").exec();
            List<String> output = out.getOut();
            if (output.isEmpty() || output.get(0).contains("bad pid")) {
                out = Shell.sh("/system/bin/ps | grep \"" + pkg + "\"").exec();
                output = out.getOut();
                if (!output.isEmpty() && !output.get(0).contains("bad pid")) {
                    for (int i = 0; i < output.size(); i++) {
                        String[] results = output.get(i).trim().replaceAll("( )+", ",").replaceAll("(\n)+", ",").split(",");
                        if (results[8].equals(pkg)) {
                            pid = Integer.parseInt(results[1]);
                        }
                    }
                }
            } else {
                for (int i = 0; i < output.size(); i++) {
                    String[] results = output.get(i).trim().replaceAll("( )+", ",").replaceAll("(\n)+", ",").split(",");
                    for (int j = 0; j < results.length; j++) {
                        if (results[j].equals(pkg)) {
                            pid = Integer.parseInt(results[j - 7]);
                        }
                    }
                }
            }
        }
        return pid;
    }

    // --- MODIFIED INJECT ROOT ---
    private boolean InjectRoot(String Lib, int pid) {
		try {
			String target = targetPackage;

			// Your injector path
			String injector = this.getApplicationInfo().nativeLibraryDir + File.separator + "libAndKittyInjector.so";

			String payload_source = this.getApplicationInfo().nativeLibraryDir + File.separator + Lib;
			String payload_dest = "/data/local/tmp/" + Lib;
			String context = "u:object_r:system_lib_file:s0";
			List<String> STDOUT = new ArrayList<>();

			// 1. Get SELinux context
			Shell.su("ls -lZ /system/lib/libandroid_runtime.so").to(STDOUT).exec();
			for (String line : STDOUT) {
				if (line.contains(" u:object_r:") && line.contains(":s0 ")) {
					context = line.substring(line.indexOf("u:object_r:"));
					context = context.substring(0, context.indexOf(' '));
				}
			}

			// 2. Copy payload to /data/local/tmp/ and set permissions
			Shell.su("cp " + payload_source + " " + payload_dest).exec();
			Shell.su("chmod 777 " + payload_dest).exec(); 
			Shell.su("chcon " + context + " " + payload_dest).exec();

			// 3. Make sure the injector itself is executable (The README states this is required)
			Shell.su("chmod 755 " + injector).exec();

			// Small delay to ensure file operations are done
			Thread.sleep(500); 

			// 4. Execute the injector using the CORRECT AndKittyInjector arguments
			// --pid: Target Process
			// --libs: The payload to inject
			// --memfd: Bypasses SELinux path restrictions (loads from memory)
			// --hide: Removes lib from memory maps (hides from anti-cheat)
			String command = String.format(Locale.ENGLISH, "%s --pid %d --libs %s --memfd --hide", injector, pid, payload_dest);

			Log.d(TAG, "Executing injection: " + command);

			List<String> injectResult = new ArrayList<>();
			Shell.su(command).to(injectResult).exec();

			// Check if Injector printed any errors
			StringBuilder outputJoined = new StringBuilder();
			for (String res : injectResult) {
				Log.d(TAG, "Injector output: " + res);
				outputJoined.append(res).append(' ');
			}
			String outLower = outputJoined.toString().toLowerCase(Locale.ENGLISH);
			if (outLower.contains("error") || outLower.contains("fail") || outLower.contains("not found")) {
				lastInjectError = outputJoined.toString().trim();
				return false;
			}

			// The injected lib spins up its JNI_OnLoad threads and opens its listening
			// socket asynchronously -- it is not guaranteed to be ready the instant the
			// injector call returns. Poll instead of checking once: this is what made
			// "Retry" pointless before, since Init()+IsConnected() right away would race
			// the lib's own startup and report Failed even when injection actually worked.
			for (int attempt = 0; attempt < 20; attempt++) { // ~5s total
				Init();
				Thread.sleep(250);
				if (IsConnected()) {
					lastInjectError = "";
					return true;
				}
			}
			lastInjectError = "Loaded into process but never connected (socket not reachable).";
			return false;
		} catch (Exception e) {
			e.printStackTrace();
			lastInjectError = String.valueOf(e.getMessage());
			return false;
		}
	}

    //Override our Start Command so the Service doesnt try to recreate itself when the App is closed
    public int onStartCommand(Intent intent, int i, int i2) {
        return Service.START_NOT_STICKY;
    }

    private boolean isViewCollapsed() {
        return rootFrame == null || mCollapsed.getVisibility() == View.VISIBLE;
    }

    //For our image a little converter
    private int convertDipToPixels(int i) {
        return (int) ((((float) i) * getResources().getDisplayMetrics().density) + 0.5f);
    }

    private int dp(int i) {
        return (int) TypedValue.applyDimension(1, (float) i, getResources().getDisplayMetrics());
    }

    //Check if we are still in the game. If now our menu and menu button will dissapear
    private boolean isNotInGame() {
        RunningAppProcessInfo runningAppProcessInfo = new RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(runningAppProcessInfo);
        return runningAppProcessInfo.importance != 100;
    }

    //Destroy our View
    public void onDestroy() {
        super.onDestroy();
        if (rootFrame != null) {
            mWindowManager.removeView(rootFrame);
        }
        if (overlayView != null) {
            overlayView.stopDrawing();
            mWindowManager.removeView(overlayView);
        }
        // Close the socket cleanly so a later Start() doesn't try to bind/connect
        // against a connection this process never released.
        try {
            Stop();
        } catch (Throwable ignored) {
        }
    }

    //Same as above so it wont crash in the background and therefore use alot of Battery life
    public void onTaskRemoved(Intent intent) {
        super.onTaskRemoved(intent);
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        stopSelf();
    }

    private void Thread() {
        if (rootFrame == null) {
            return;
        }
    }

    private class EditTextString {
        private String text;

        public void setString(String s) {
            text = s;
        }

        public String getString() {
            return text;
        }
    }

    private class EditTextNum {
        private int val;

        public void setNum(int i) {
            val = i;
        }

        public int getNum() {
            return val;
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

