import subprocess, sys, threading, tkinter as tk
from get_names import NAMES

root = tk.Tk()
root.title("KnowHow Installer")
picks = {}
for mod, label in NAMES.items():
    picks[mod] = tk.BooleanVar(value=True)
    tk.Checkbutton(root, text=label, variable=picks[mod]).pack(anchor="w")
log = tk.Text(root, height=12, width=70)

def run(skip):
    p = subprocess.Popen([sys.executable, "-u", "get_mods.py", *skip],
                         stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    for line in p.stdout:
        root.after(0, lambda t=line: (log.insert("end", t), log.see("end")))
    root.after(0, lambda: (log.insert("end", "Finished.\n"), go.config(state="normal")))

def start():
    go.config(state="disabled")
    skip = [m for m, v in picks.items() if not v.get()]
    threading.Thread(target=run, args=(skip,), daemon=True).start()

go = tk.Button(root, text="Download selected", command=start)
go.pack(pady=4)
log.pack()
root.mainloop()
