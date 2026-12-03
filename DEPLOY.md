# Deploying StaffHub (Render, using the Dockerfile)

## Before you deploy - read this
1. **Data persistence.** The database is a file. On a free host with no disk, it is wiped on every restart/redeploy.
   Attach a persistent disk mounted at `/data` (paid on Render), or you will lose data.
2. **Login.** The site has an admin login. The default password is public in the README, so on Render add environment
   variables `ADMIN_USERNAME` and `ADMIN_PASSWORD` (Environment tab) before sharing the link.
3. **Sample data** is created automatically whenever the database is empty (so also after every free-plan wipe).

## Steps
1. Create a GitHub account and a new **private** repository named `staffhub`.
2. In the project folder (PowerShell):
   ```
   git init
   git add .
   git commit -m "StaffHub"
   git branch -M main
   git remote add origin https://github.com/<your-username>/staffhub.git
   git push -u origin main
   ```
3. Go to https://render.com, sign up, then **New > Web Service** and connect the GitHub repo.
4. Settings: **Runtime = Docker** (it finds the Dockerfile automatically). Pick an instance type.
5. For persistence: **Disks > Add Disk**, mount path `/data`, size 1 GB.
6. Click **Create Web Service**. The first build takes several minutes. Your site will be at `https://<name>.onrender.com`.

## Notes
- The app reads the port from `PORT` (Render sets it) and the database path from `DB_PATH` (set to `/data/staffhub` in the Dockerfile).
- To let a real fingerprint device post scans, set `DEVICE_API_KEY` to a long random secret (the `/api/scan` endpoint stays off without it). For a class demo, the on-screen simulator is enough.
- The H2 console is disabled by default. Do not enable it on a public site.
- Free instances sleep when idle; the first visit afterwards is slow.
