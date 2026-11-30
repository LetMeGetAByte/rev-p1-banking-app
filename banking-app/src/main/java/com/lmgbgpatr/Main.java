package com.lmgbgpatr;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.lmgbgpatr.dto.RetrievalRequest;
import com.lmgbgpatr.dto.RetrievalResult;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.service.Bridge;
import com.lmgbgpatr.ui.App;
import com.lmgbgpatr.ui.states.AppState;

public class Main {

    public static void main(String[] args) throws Exception {
        AppState state = new AppState();
        Bridge bridge = new Bridge(state);
        new App(state, bridge).run();
    }
}