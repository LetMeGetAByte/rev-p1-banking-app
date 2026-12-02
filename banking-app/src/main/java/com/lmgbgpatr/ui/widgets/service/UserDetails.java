package com.lmgbgpatr.ui.widgets.service;

import static dev.tamboui.toolkit.Toolkit.table;

import com.lmgbgpatr.model.User;
import com.lmgbgpatr.ui.Renderable;

import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.widgets.table.Row;

public class UserDetails extends Renderable {

    private static User prevUser;
    private static User user;

    public static int getWidth() {
        int maxDetailWidth = (int) (Math.max(
            CharWidth.of("Username: " + user.username()),
            Math.max(
                CharWidth.of("First Name: " + user.fname()),
                Math.max(
                    CharWidth.of("Last Name: " + user.lname()),
                    CharWidth.of("Level: " + user.level().toString())
                )
            )
        ) * 1.75);

        return maxDetailWidth;
    }

    public static Element render() {
        int userID = ctx.state().get("selectedUser", Integer.class);
        prevUser = user;
        user = ctx.cache().getUsers().stream()
                .filter(acc -> acc.id() == userID)
                .findFirst()
                .orElse(prevUser);

        return table().rows(
            Row.from("Username:", user.username()),
            Row.from("First Name:", user.fname()),
            Row.from("Last Name:", user.lname()),
            Row.from("Level:", user.level().toString())
        );
    }
}
