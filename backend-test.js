async function test() {
    try {
        const ts = Date.now();
        const email = `testlead${ts}@example.com`;

        console.log(`Registering ${email} as TEAM_LEAD...`);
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
        if (!regRes.ok) throw new Error('Registration failed: ' + JSON.stringify(regData));

        const token = regData.accessToken;
        console.log('Registration success!');
        console.log('User info returned:', JSON.stringify(regData.user, null, 2));

        console.log('\nCreating group as TEAM_LEAD...');
        const groupRes = await fetch('http://localhost:8080/api/groups', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({
                name: `Test Group ${ts}`,
                description: 'Testing group creation'
            })
        });

        console.log('Group response status:', groupRes.status);
        const groupText = await groupRes.text();
        console.log('Group response:', groupText);

        if (groupRes.ok) {
            console.log('\n✅ GROUP CREATION WORKS!');
        } else {
            console.log('\n❌ GROUP CREATION FAILED.');
        }
    } catch (e) {
        console.error('Error:', e.message);
    }
}

test();
