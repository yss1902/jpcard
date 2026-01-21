import requests
import json

BASE_URL = "http://localhost:8080/api"

def test_anonymous_notice():
    print("Testing Anonymous Notice Creation...")
    try:
        files = {
            'title': (None, 'Anon Notice'),
            'content': (None, 'Content'),
            'isNotice': (None, 'true')
        }
        res = requests.post(f"{BASE_URL}/posts", files=files)
        if res.status_code != 200:
            print(f"Failed to create post: {res.status_code} {res.text}")
            return False

        data = res.json()
        print(f"Response: {data}")
        if data.get('isNotice') == False:
            print("SUCCESS: Anonymous user cannot create notice.")
            return True
        else:
            print("FAILURE: Anonymous user CREATED a notice!")
            return False
    except Exception as e:
        print(f"Error: {e}")
        return False

def test_manager_notice():
    print("\nTesting Manager Notice Creation...")
    try:
        # Login
        res = requests.post(f"{BASE_URL}/auth/login", json={"username": "manager", "password": "password"})
        if res.status_code != 200:
            print(f"Login failed: {res.status_code} {res.text}")
            return False
        token = res.json()['token']

        headers = {"Authorization": f"Bearer {token}"}
        files = {
            'title': (None, 'Manager Notice'),
            'content': (None, 'Content'),
            'isNotice': (None, 'true')
        }
        res = requests.post(f"{BASE_URL}/posts", headers=headers, files=files)
        if res.status_code != 200:
            print(f"Failed to create post: {res.status_code} {res.text}")
            return False

        data = res.json()
        print(f"Response: {data}")
        if data.get('isNotice') == True:
            print("SUCCESS: Manager user CAN create notice.")
            return True
        else:
            print("FAILURE: Manager user COULD NOT create notice!")
            return False
    except Exception as e:
        print(f"Error: {e}")
        return False

if __name__ == "__main__":
    anon = test_anonymous_notice()
    manager = test_manager_notice()

    if anon and manager:
        print("\nALL TESTS PASSED")
    else:
        print("\nTESTS FAILED")
        exit(1)
