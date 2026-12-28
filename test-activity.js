const fs = require('fs');

async function testAll() {
    let results = {};
    try {
        const ts = Date.now();
        const email = `testlead_${ts}@example.com`;

        const regRes = await fetch('http://localhost:8080/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: `lead${ts}`,
                email: email,
                password: 'password123',
                role: 'TEAM_LEAD'
            })
        });

        const regData = await regRes.json();
        const token = regData.accessToken;
        results.register = regRes.ok ? "Success" : regData;

        const groupRes = await fetch('http://localhost:8080/api/groups', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                name: `Test Group ${ts}`,
                description: 'Testing activity and git operations.'
            })
        });

        const groupData = await groupRes.json();
        const groupId = groupData.id;
        results.createGroup = groupRes.ok ? "Success" : groupData;

        const actRes = await fetch(`http://localhost:8080/api/groups/${groupId}/activities`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                fileName: "TestFile.java",
                filePath: "/src/main/java/TestFile.java",
                activityNote: "Implemented test method",
                branchName: "main"
            })
        });
        results.logActivity = actRes.ok ? await actRes.json() : await actRes.text();

        const actGetRes = await fetch(`http://localhost:8080/api/groups/${groupId}/activities`, {
            method: 'GET',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        results.getActivities = actGetRes.ok ? await actGetRes.json() : await actGetRes.text();

        const syncRes = await fetch(`http://localhost:8080/api/groups/${groupId}/git/sync`, {
            method: 'POST',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        results.syncGit = syncRes.ok ? await syncRes.json() : await syncRes.text();

        const branchesRes = await fetch(`http://localhost:8080/api/groups/${groupId}/git/branches`, {
            method: 'GET',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        results.getBranches = branchesRes.ok ? await branchesRes.json() : await branchesRes.text();

        const predRes = await fetch(`http://localhost:8080/api/groups/${groupId}/predictions/analyze`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                sourceBranch: "feature/test",
                targetBranch: "main"
            })
        });
        results.analyzePrediction = predRes.ok ? await predRes.json() : await predRes.text();

        const predGetRes = await fetch(`http://localhost:8080/api/groups/${groupId}/predictions`, {
            method: 'GET',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        results.getPredictions = predGetRes.ok ? await predGetRes.json() : await predGetRes.text();

    } catch (e) {
        results.error = e.message;
    }
    fs.writeFileSync('test-results.json', JSON.stringify(results, null, 2));
}

testAll();
