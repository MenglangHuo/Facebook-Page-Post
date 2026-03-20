# 📘 How to Get a Facebook Page Access Token
### (For posting to your Facebook Page from an app or scheduler)

**Last verified:** March 2026 · Graph API v21.0

---

## 🎯 What You'll End Up With

By the end of this guide, you'll have two values to paste into your application:

| Value | What It Looks Like | What It's For |
|---|---|---|
| **Page ID** | A long number, e.g. `123456789012345` | Identifies your Facebook Page |
| **Page Access Token** | Starts with `EAA…`, very long string | Lets your app post on the Page — **never expires** |

---

## ✅ Before You Start — Checklist

- [ ] You have a **personal Facebook account**
- [ ] That account is an **Admin** of the Facebook Page you want to post to
- [ ] You can log in to Facebook right now

> 💡 **Not sure if you're an Admin?** Go to your Facebook Page → click **Manage** → **Page Access**. Your name should appear under "People with Facebook access" with the role **Admin**.

---

## Part 1 — Create a Facebook Developer App

> ⏱ This takes about 5 minutes. You only do this once.

**Step 1.** Open this link in your browser:
👉 **https://developers.facebook.com/**

**Step 2.** Click **Log In** (top right) and sign in with the Facebook account that manages your Page.

**Step 3.** Click **My Apps** in the top-right corner → then click **Create App**.

**Step 4.** When asked "What do you want your app to do?", choose:
- **Other** → click **Next**

> ⚠️ If you don't see "Other", choose **Consumer** instead.

**Step 5.** On the next screen, choose the app type:
- Select **None** → click **Next**

**Step 6.** Fill in the app details:
- **App name**: Type anything, e.g. `My Page Poster`
- **App contact email**: Your email address

Then click **Create App**. Complete any security check (CAPTCHA) if it appears.

**Step 7.** You'll land on your **App Dashboard**. Find and copy these two values — save them somewhere safe (Notepad, Notes app, etc.):

```
App ID:      (the big number shown at the top of the page)
App Secret:  click "Show" to reveal it, then copy it
```

> 🔒 Keep your **App Secret** private. Never share it publicly.

---

## Part 2 — Generate a Short-Lived Token

> ⏱ Takes 2 minutes. This token expires in ~1 hour — that's fine, we'll convert it next.

**Step 1.** Open this link in a **new tab** (keep your App Dashboard open):
👉 **https://developers.facebook.com/tools/explorer/**

**Step 2.** In the top-right area of the page, find the **Meta App** dropdown and select the app you just created (`My Page Poster`).

**Step 3.** Click the blue **Generate Access Token** button (or **Get Token → Get User Access Token** if that's what you see).

**Step 4.** A permissions popup will appear. Check all three of these boxes:
- ☑️ `pages_show_list`
- ☑️ `pages_read_engagement`
- ☑️ `pages_manage_posts`

Then click **Continue** → **Continue** → **Save**.

**Step 5.** You'll see a long token appear in the **Access Token** field. This is your **short-lived User Token**.

> 📌 **Keep this browser tab open** — you'll come back to it in Part 4.

---

## Part 3 — Convert to a Long-Lived Token (~60 days)

> The short-lived token expires in about 1 hour. This step upgrades it to ~60 days, which we need to get a *permanent* token in the next step.

**Step 1.** Open a **new browser tab**.

**Step 2.** Copy the URL below, then **replace the three placeholder values** before pressing Enter:

```
https://graph.facebook.com/v21.0/oauth/access_token?grant_type=fb_exchange_token&client_id=YOUR_APP_ID&client_secret=YOUR_APP_SECRET&fb_exchange_token=YOUR_SHORT_LIVED_TOKEN
```

**Replace:**
- `YOUR_APP_ID` → the App ID you saved in Part 1
- `YOUR_APP_SECRET` → the App Secret you saved in Part 1
- `YOUR_SHORT_LIVED_TOKEN` → the token you got in Part 2

**Step 3.** Press **Enter**. The page will show a JSON response like this:

```json
{
  "access_token": "EAAxxxxxxxxxxxxxxxx...",
  "token_type": "bearer"
}
```

**Step 4.** Copy the value of `"access_token"` — this is your **long-lived User Token** (~60 days).

---

## Part 4 — Get the Permanent Page Token + Your Page ID

> This is the final step. The token you get here **never expires**.

**Step 1.** Go back to the **Graph API Explorer tab** you left open in Part 2.

**Step 2.** Find the **Access Token** field and **replace** whatever token is there with your **long-lived token** from Part 3.

**Step 3.** In the query field (the text box that shows something like `/me`), type exactly:

```
me/accounts
```

Then click the blue **Submit** button (▶).

**Step 4.** A list of your Facebook Pages will appear. Find your Page and look for:

```json
{
  "access_token": "EAAxxxxxxxxxxxxxxxx...",   ← This is your PERMANENT Page Token ✅
  "id": "123456789012345"                     ← This is your Page ID ✅
}
```

Copy both values and save them. **These are what you paste into your application.**

---

## 🔍 Optional — Verify Your Token

Want to double-check that your token is valid and won't expire?

1. Open: 👉 **https://developers.facebook.com/tools/debug/accesstoken/**
2. Paste your **Page Access Token** into the field
3. Click **Debug**
4. Under **"Expires"**, it should say **Never** ✅

---

## 🗂 Summary — Your Final Values

```
Page ID:           _________________________________
Page Access Token: _________________________________
```

Paste these into your application's configuration and you're done!

---

## ❓ Troubleshooting

| Problem | Solution |
|---|---|
| "You don't have permission" error | Make sure you're logged in as the Page Admin |
| `me/accounts` returns an empty list | The logged-in account isn't an Admin of any Page |
| Token shows as "expired" in the debugger | Redo Parts 2–4 with a fresh short-lived token |
| App Secret not visible | Go to App Dashboard → **App Settings → Basic** → click **Show** |
| Can't find "Other" app type | Choose **Consumer** instead — it works the same way |