from datetime import date, timedelta
from flask import Blueprint, request, jsonify
from sqlalchemy import func
from app.extensions import db
from app.models.budget import Budget
from app.models.expense import Expense
from app.utils.decorators import token_required

budgets_api = Blueprint('budgets_api', __name__)


def get_budget_utilization(budget, user_id):
    """Calculate budget utilization."""
    today = date.today()
    if budget.period == 'monthly':
        start = date(today.year, budget.month or today.month, 1)
        if (budget.month or today.month) == 12:
            end = date(today.year + 1, 1, 1) - timedelta(days=1)
        else:
            end = date(today.year, (budget.month or today.month) + 1, 1) - timedelta(days=1)
    else:
        start = today - timedelta(days=today.weekday())
        end = start + timedelta(days=6)

    query = db.session.query(func.sum(Expense.amount)).filter(
        Expense.user_id == user_id,
        Expense.date >= start,
        Expense.date <= end,
    )
    if budget.category_id:
        query = query.filter(Expense.category_id == budget.category_id)

    spent = query.scalar() or 0
    budget_amount = float(budget.amount)
    utilization = (float(spent) / budget_amount * 100) if budget_amount > 0 else 0

    return {
        'spent': float(spent),
        'budget': budget_amount,
        'remaining': budget_amount - float(spent),
        'utilization': round(utilization, 1),
    }


@budgets_api.route('', methods=['GET'])
@token_required
def list_budgets(current_user):
    """
    List budgets with utilization
    ---
    tags:
      - Budgets
    security:
      - Bearer: []
    responses:
      200:
        description: List of budgets with utilization data
    """
    budgets = Budget.query.filter_by(user_id=current_user.id, is_active=True).all()
    result = []
    for b in budgets:
        data = b.to_dict()
        util = get_budget_utilization(b, current_user.id)
        data.update(util)
        result.append(data)
    return jsonify({'success': True, 'data': result}), 200


@budgets_api.route('', methods=['POST'])
@token_required
def create_budget(current_user):
    """
    Create a budget
    ---
    tags:
      - Budgets
    security:
      - Bearer: []
    parameters:
      - in: body
        name: body
        required: true
        schema:
          type: object
          required:
            - amount
            - period
          properties:
            category_id:
              type: integer
              description: null for overall budget
            amount:
              type: number
              example: 8000.00
            period:
              type: string
              enum: [weekly, monthly]
            month:
              type: integer
              description: 1-12 for monthly
            year:
              type: integer
            alert_threshold:
              type: integer
              default: 80
              description: Percentage threshold for alerts
            auto_adjust:
              type: boolean
              default: false
    responses:
      201:
        description: Budget created
    """
    data = request.get_json()
    if not data:
        return jsonify({'success': False, 'error': {'code': 'INVALID_INPUT', 'message': 'Request body is required'}}), 400

    budget = Budget(
        user_id=current_user.id,
        category_id=data.get('category_id'),
        amount=float(data.get('amount', 0)),
        period=data.get('period', 'monthly'),
        month=data.get('month'),
        year=data.get('year'),
        alert_threshold=data.get('alert_threshold', 80),
        auto_adjust=data.get('auto_adjust', False),
    )
    db.session.add(budget)
    db.session.commit()
    return jsonify({'success': True, 'data': budget.to_dict(), 'message': 'Budget created'}), 201


@budgets_api.route('/<int:budget_id>', methods=['GET'])
@token_required
def get_budget(current_user, budget_id):
    """
    Get budget details with utilization
    ---
    tags:
      - Budgets
    security:
      - Bearer: []
    parameters:
      - name: budget_id
        in: path
        required: true
        type: integer
    responses:
      200:
        description: Budget details
    """
    budget = Budget.query.get_or_404(budget_id)
    if budget.user_id != current_user.id:
        return jsonify({'success': False, 'error': {'code': 'FORBIDDEN', 'message': 'Access denied'}}), 403
    data = budget.to_dict()
    data.update(get_budget_utilization(budget, current_user.id))
    return jsonify({'success': True, 'data': data}), 200


@budgets_api.route('/<int:budget_id>', methods=['PUT'])
@token_required
def update_budget(current_user, budget_id):
    """
    Update a budget
    ---
    tags:
      - Budgets
    security:
      - Bearer: []
    parameters:
      - name: budget_id
        in: path
        required: true
        type: integer
      - in: body
        name: body
        schema:
          type: object
          properties:
            amount:
              type: number
            category_id:
              type: integer
            period:
              type: string
            alert_threshold:
              type: integer
            auto_adjust:
              type: boolean
    responses:
      200:
        description: Budget updated
    """
    budget = Budget.query.get_or_404(budget_id)
    if budget.user_id != current_user.id:
        return jsonify({'success': False, 'error': {'code': 'FORBIDDEN', 'message': 'Access denied'}}), 403

    data = request.get_json()
    if 'amount' in data:
        budget.amount = float(data['amount'])
    if 'category_id' in data:
        budget.category_id = data['category_id']
    if 'period' in data:
        budget.period = data['period']
    if 'alert_threshold' in data:
        budget.alert_threshold = data['alert_threshold']
    if 'auto_adjust' in data:
        budget.auto_adjust = data['auto_adjust']

    db.session.commit()
    return jsonify({'success': True, 'data': budget.to_dict(), 'message': 'Budget updated'}), 200


@budgets_api.route('/<int:budget_id>', methods=['DELETE'])
@token_required
def delete_budget(current_user, budget_id):
    """
    Delete a budget
    ---
    tags:
      - Budgets
    security:
      - Bearer: []
    parameters:
      - name: budget_id
        in: path
        required: true
        type: integer
    responses:
      200:
        description: Budget deleted
    """
    budget = Budget.query.get_or_404(budget_id)
    if budget.user_id != current_user.id:
        return jsonify({'success': False, 'error': {'code': 'FORBIDDEN', 'message': 'Access denied'}}), 403
    db.session.delete(budget)
    db.session.commit()
    return jsonify({'success': True, 'message': 'Budget deleted'}), 200
