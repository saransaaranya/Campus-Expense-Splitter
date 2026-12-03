# Smart Campus Expense Splitter

A Java Swing desktop application for tracking shared student expenses (hostel groceries, trips, group dinners, project printing) and working out who owes whom.

Course project for **CS F213 Object Oriented Programming**, BITS Pilani Dubai Campus, Semester I 2026-27.

## Team

| Name | ID |
|---|---|
| Arjun Ramanathan | 2025A7PS0504U |
| Saaranya Saran | 2025A7PS0447U |
| MD Danyal Waseem | 2025A7PS0456U |
| Snowy Dabre | 2025A7PS0427U |
| Navya Baid | 2025ACPS0176U |

## Features

- **Home**: everyone you track and their overall balance per currency (owes / is owed / settled). Search, filters, sorting (including oldest debt first), settle up
- **You**: set your name from the profile icon. You always sit at the top of every list, highlighted, as "(You)" or "Name (You)"
- **Personal**: your own spending and income, a month view (or all time), money left over, budget status, and your share of group expenses shown as read-only lines (can be hidden)
- **Budgets**: a monthly limit per category, with progress bars, warnings at 80% and over the limit, and a month-end forecast
- **Cash check**: count your cash at the start and now, and the difference is added as one entry
- **IOUs**: money between you and one other person, either direction, no group needed. Part payments, payment history, how long each one has been open
- **Savings**: goals with a target, optional deadline and progress bar. Add money over time, going past the target is allowed, close goals when done
- **Insights**: spending by category (donut chart), daily average, month-end forecast, budgets, and the last 6 months (bar chart)
- **Repeating**: weekly or monthly personal entries and IOUs (rent, allowance, subscriptions). Missed ones are added the next time the app opens. Pause, edit or stop any of them
- **Groups**: members, expenses (Food / Travel / Rent / Other; Equal / Custom / Percentage split), balances, "who owes whom" and a "paid back" history
- Everything is editable, dates default to today with a calendar picker, and "Mark paid" fills in the full amount (smaller = part payment, overpaying is blocked)
- Lists sort in several ways, including a custom drag-to-reorder mode. Click selects, Ctrl/Shift+click selects several, then use bulk actions (colour, delete, mark paid, settle up) or right-click
- **Undo**: deletes and payments show an "Undo" bar for a few seconds
- **Hide amounts**: the eye button masks every amount, handy when the screen is shared or projected
- **Optional PIN**: off by default. If set, the app asks for it on opening (Ctrl+L locks it straight away). It hides the app from casual eyes; it does not encrypt the data file
- Colour tags on any item; demo data sits next to real data, marked "(Demo)", and is removed in one click
- Same-name check: typing an existing name asks "Same person?" (Enter = same person, adding a new one needs a click)
- Popups close when you click outside them
- Multiple currencies, always totalled separately (never converted)
- Light and dark themes
- Offline and single-user: data is saved on this computer only (`%APPDATA%\\SmartCampusExpenseSplitter` on Windows, `~/.smart-campus-expense-splitter` elsewhere) with safe saves; only one copy of the app can run at a time
- Export a readable text report or spreadsheet (CSV) files of everything

## How to run

Requires Java 8 or later (JDK to compile, JRE/JDK to run). Java 17 or newer is recommended: on high-resolution Windows screens it draws the UI sharply, while Java 8 is stretched by Windows and looks blurry.

**Easiest (Windows):** double-click `Start.bat`. It finds the newest Java on the computer (skipping Java 8) and opens the app.

You can also run `java -jar SmartCampusExpenseSplitter.jar` with Java 9 or newer. Double-clicking the `.jar` directly may open it with an old Java 8, which Windows stretches on high-resolution screens, so the text looks blurry. The app shows a warning when that happens.

**Compile and run from source (Windows):** double-click `run.bat`, or in Command Prompt from this folder:

```
javac -encoding UTF-8 -d bin -sourcepath src src\splitter\Main.java src\splitter\storage\SampleData.java
java -cp bin;src splitter.Main
```

(`src` is on the classpath only so the bundled Inter font files can be found.)

**macOS / Linux:** `sh run.sh`

Data is saved in the app data folder listed above (the profile window shows the exact path and has an "Open data folder" button). Exported reports go into its `reports` subfolder.

## Project structure

```
src/splitter/
  Main.java                    entry point (single-instance check, load, start UI)
  model/      TrackedItem (abstract: id, demo flag, colour, created/modified), Person, Iou, Repayment,
              LedgerEntry, Expense (abstract), FoodExpense, TravelExpense, RentExpense, OtherExpense,
              Group, Settlement, Debt, Budget, SavingsGoal, RecurringRule, ColorTag (enum), AppData, Summary
  split/      Splittable (interface), EqualSplit, CustomSplit, PercentageSplit
  exception/  SplitterException, InvalidAmountException, InvalidSplitException, MemberException
  storage/    DataStore (interface), FileManager, AutoSaver (thread), InstanceLock, PinLock, SampleData
  gui/        MainGUI, Page (abstract), HomePage, PersonalPage, IousPage, SavingsPage, InsightsPage,
              RepeatingPage, GroupPage, PersonDialog, ProfileDialog, IouDialog, EntryDialog, PayDialog,
              GroupDialog, GoalDialog, BudgetsDialog, BudgetRow, RepeatDialog, CashCheckDialog,
              CategoriesDialog, AddExpenseDialog, PersonField, Dialogs, Format, Theme, Refreshable
  gui/widgets ListView (generic list: sort, custom drag order, multi-select actions), Cell, DateField,
              MonthSwitcher, DonutChart, BarChart, BackdropPanel,
              ColorPicker, ColorMenu, RoundedButton, RoundedPanel, StatCard,
              FlatTextField, SegmentedControl, NavItem, CheckIcon, AvatarIcon, LineIcon, LogoIcon,
              TopFitLayout, ModernScrollBarUI, ModernComboBoxUI, Styles
  gui/fonts   Inter font (SIL Open Font License)
```

## Java concepts used

| Concept | Where |
|---|---|
| Inheritance | Person / Iou / LedgerEntry / Expense / Group / Settlement extend TrackedItem; four Expense subclasses; custom exceptions extend SplitterException; pages extend Page; widgets extend Swing classes; AutoSaver extends Thread |
| Abstract classes + polymorphism | TrackedItem.getLabel(); Expense.getCategory(), getTotalAmount(), getDetails(); Page.title()/refresh() |
| Interfaces | Splittable, DataStore, Refreshable, Icon (LineIcon, AvatarIcon, CheckIcon), TableCellRenderer, functional interfaces in ListView |
| Generics | ListView<T>, AppData.move<T>(), typed collections throughout |
| Enums | ColorTag, Iou.Direction, LedgerEntry.Type, RoundedButton.Kind, LineIcon.Shape |
| Encapsulation | Private fields, validating setters, getters return copies of internal lists |
| Method overloading | Group.addExpense(Expense) and Group.addExpense(Expense, Splittable) |
| Exception handling | Custom checked exceptions, try-with-resources, multi-catch, validation errors shown in dialogs |
| Collections & lambdas | ArrayList, HashMap/LinkedHashMap, Comparator chains for sorting, lambdas for list columns and actions |
| File handling | Serialization with atomic save (temp file + move), unreadable-file backup, text report export, file lock |
| Multithreading | AutoSaver thread; InstanceLock listener thread (brings the open window to front); Swing timers (undo bar, auto-scroll, PIN cool-down) |
| Security basics | PIN stored only as a salted, repeated SHA-256 hash (MessageDigest, SecureRandom) |
| Date/time API | LocalDate, YearMonth, ChronoUnit for months, repeats, ages and forecasts |
| Networking (small) | Loopback socket so a second launch tells the first window to come forward |
