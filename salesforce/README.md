# Salesforce screen
An Apex class calls the visit service, and a Lightning Web Component shows the result.

## Set it up
1. Sign up for a free [Developer Edition](https://developer.salesforce.com/signup) and install the [Salesforce CLI](https://developer.salesforce.com/tools/salesforcecli).
2. Give the visit service a public HTTPS address, because Salesforce can't reach your computer. In a Codespace, open **Ports**, right-click port 8081 and make it public while you test. Use your own passwords in `.env` first.
3. In Salesforce Setup, open **Named Credentials** and choose **New Legacy**. Set:
   - Label `Visit Service`, name `Visit_Service`
   - URL: the public address, without a slash at the end
   - Identity type **Named Principal**, protocol **Password Authentication**, username `viewer`, and your `VIEWER_PASSWORD`
4. From this folder:
```
sf org login web --set-default
sf project deploy start --source-dir force-app
sf apex run test --class-names VisitControllerTest --result-format human --wait 10
```
5. In Setup, open **Lightning App Builder**, create an app page, drag on **Clinical visits**, save and activate.
6. Enter patient number 1 and choose **Show visits**.
